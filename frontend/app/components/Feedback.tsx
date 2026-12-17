import { Icon } from "./Icon";

export function Feedback({ message, error = false }: { message: string; error?: boolean }) {
  return <div className={`inline-message ${error ? "message-error" : "message-success"}`} role="status"><Icon name={error ? "alert" : "check"} size={16} />{message}</div>;
}

export function EmptyState({ icon, title, description }: { icon: string; title: string; description: string }) {
  return <div className="empty-state"><span><Icon name={icon} size={21} /></span><strong>{title}</strong><p>{description}</p></div>;
}
