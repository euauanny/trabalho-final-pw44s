import { labels } from "./types";
import type { Status } from "./types";
export function StatusBadge({ status }: { status: Status }) {
  return (
    <span className={`status-badge status-${status.toLowerCase()}`}>
      {labels[status]}
    </span>
  );
}
export function ErrorNotice({ message }: { message: string }) {
  return message ? (
    <div className="admin-error" role="alert">
      {message}
    </div>
  ) : null;
}
export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
  busy = false,
}: {
  page: number;
  totalPages: number;
  totalElements: number;
  onChange: (page: number) => void;
  busy?: boolean;
}) {
  return (
    <div className="admin-pagination">
      <span>
        {totalElements} registro(s) · Página {totalPages === 0 ? 0 : page + 1}{" "}
        de {totalPages}
      </span>
      <div>
        <button
          disabled={busy || page === 0}
          onClick={() => onChange(page - 1)}
        >
          Anterior
        </button>
        <button
          disabled={busy || page + 1 >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          Próxima
        </button>
      </div>
    </div>
  );
}
