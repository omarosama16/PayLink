import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
import exec from 'k6/execution';
import encoding from 'k6/encoding';

const baseUrl = __ENV.PAYLINK_BASE_URL || 'http://localhost:8080';
const password = __ENV.PAYLINK_LOAD_PASSWORD || 'password123';
const successfulPayments = new Counter('successful_payments');
const scheduledPayments = 6000;
const customerCount = 2000;

export const options = {
  scenarios: {
    payment_throughput: {
      executor: 'constant-arrival-rate',
      rate: 100,
      timeUnit: '1s',
      duration: '1m',
      preAllocatedVUs: 100,
      maxVUs: 300,
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
    dropped_iterations: ['count==0'],
  },
};

export function setup() {
  const response = http.get(`${baseUrl}/actuator/health`);
  if (response.status !== 200) {
    throw new Error(`PayLink health check failed with HTTP ${response.status}`);
  }
}

export default function () {
  const iteration = exec.scenario.iterationInTest;
  if (iteration >= scheduledPayments) return;

  // Three 10,000 EGP payments per VERIFIED customer stay within the daily cap.
  const customerNumber = Math.floor(iteration / 3) + 1;
  const suffix = customerNumber.toString(16).padStart(12, '0');
  const customerId = `10000000-0000-4000-8000-${suffix}`;
  const phone = `+201990${customerNumber.toString().padStart(7, '0')}`;
  const accountReference = `nfr3-meter-${customerNumber}`;
  const authorization = `Basic ${encoding.b64encode(`${phone}:${password}`)}`;
  const payload = {
    customerId,
    serviceId: '00000000-0000-0000-0000-000000000201',
    amount: 10000,
    idempotencyKey: `nfr3-payment-${iteration}`,
    accountReference,
    fields: { meterNumber: accountReference, mockOutcome: 'SUCCESS' },
  };
  const response = http.post(`${baseUrl}/api/payments`, JSON.stringify(payload), {
    headers: { Authorization: authorization, 'Content-Type': 'application/json' },
    timeout: '15s',
  });
  const valid = check(response, {
    'payment accepted': (res) => res.status === 200 || res.status === 201,
    'payment completed': (res) => {
      if (res.status !== 200 && res.status !== 201) return false;
      try {
        return JSON.parse(res.body).state === 'Completed';
      } catch {
        return false;
      }
    },
  });
  if (valid) successfulPayments.add(1);
}
