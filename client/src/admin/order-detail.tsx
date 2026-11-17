import { useRemote } from "./use-remote";
import { usePermissions } from "./use-permissions";
import { useCallback, useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { adminApi, errorMessage } from "./api";
import { labels, money, dateTime } from "./types";
import type { Status, DocumentType, Attachment } from "./types";
import { ErrorNotice, StatusBadge } from "./shared";
const documentLabels: Record<DocumentType, string> = {
  NOTA_FISCAL: "Nota fiscal",
  COMPROVANTE_PAGAMENTO: "Comprovante de pagamento",
  OUTRO: "Outro documento",
};
export function OrderDetailPage() {
  const { id } = useParams();
  const orderId = Number(id);
  const { canEdit } = usePermissions();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [success, setSuccess] = useState("");
  const [retry, setRetry] = useState(0);
  const [status, setStatus] = useState<Status | "">("");
  const [type, setType] = useState<DocumentType>("NOTA_FISCAL");
  const [file, setFile] = useState<File>();
  const fileInput = useRef<HTMLInputElement>(null);
  const [preview, setPreview] = useState<{ url: string; file: Attachment }>();
  useEffect(() => {
    if (!preview) return;
    return () => URL.revokeObjectURL(preview.url);
  }, [preview]);
  const load = useCallback(
    () =>
      Number.isSafeInteger(orderId) && orderId > 0
        ? adminApi.order(orderId)
        : Promise.reject(new Error("Número de pedido inválido.")),
    [orderId],
  );
  const {
    data: order,
    error: loadError,
    setData: setOrder,
  } = useRemote(`${orderId}:${retry}`, load);
  async function changeStatus(event: FormEvent) {
    event.preventDefault();
    if (!status) return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      setOrder(await adminApi.status(orderId, status));
      setStatus("");
      setSuccess(
        "Situação atualizada. O e-mail ao cliente foi colocado na fila de envio.",
      );
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  async function upload(event: FormEvent) {
    event.preventDefault();
    if (!file) return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await adminApi.upload(orderId, type, file);
      setOrder(await adminApi.order(orderId));
      setFile(undefined);
      if (fileInput.current) fileInput.current.value = "";
      setSuccess("Documento anexado com sucesso.");
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  async function openFile(attachment: Attachment, download: boolean) {
    setError("");
    setBusy(true);
    try {
      const blob = await adminApi.file(orderId, attachment.id);
      const url = URL.createObjectURL(blob);
      if (download) {
        const a = document.createElement("a");
        a.href = url;
        a.download = attachment.filename;
        document.body.append(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      } else {
        setPreview({ url, file: attachment });
      }
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <Link className="admin-back" to="/admin/orders">
        <i className="pi pi-arrow-left" /> Voltar para pedidos
      </Link>
      <ErrorNotice message={error || loadError} />
      {(error || loadError) && !order && (
        <button onClick={() => setRetry((v) => v + 1)}>Tentar novamente</button>
      )}
      {success && (
        <p className="admin-success" role="status">
          {success}
        </p>
      )}
      {!order && !error && !loadError && (
        <p role="status">Carregando pedido…</p>
      )}
      {order && (
        <>
          <div className="admin-page-heading">
            <div>
              <p className="admin-eyebrow">DETALHES DO PEDIDO</p>
              <h1>Pedido #{order.id}</h1>
              <p>Realizado em {dateTime(order.date)}</p>
            </div>
            <StatusBadge status={order.status} />
          </div>
          <div className="detail-grid">
            <div>
              <section className="admin-card">
                <div className="card-heading">
                  <h2>Itens do pedido</h2>
                  <span>{order.items.length} produto(s)</span>
                </div>
                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>Produto</th>
                        <th>Quantidade</th>
                        <th>Preço</th>
                        <th>Subtotal</th>
                      </tr>
                    </thead>
                    <tbody>
                      {order.items.map((item, i) => (
                        <tr key={`${item.productId}-${i}`}>
                          <td>{item.name}</td>
                          <td>{item.quantity}</td>
                          <td className="nowrap">{money(item.price)}</td>
                          <td className="nowrap">
                            {money(item.price * item.quantity)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <div className="order-total">
                  <span>Total do pedido</span>
                  <strong>{money(order.total)}</strong>
                </div>
              </section>
              <section className="admin-card">
                <div className="card-heading">
                  <h2>Documentos anexados</h2>
                </div>
                {order.attachments.length === 0 ? (
                  <p className="section-padding muted">
                    Nenhum documento anexado.
                  </p>
                ) : (
                  <ul className="attachment-list">
                    {order.attachments.map((a) => (
                      <li key={a.id}>
                        <i className="pi pi-file" />
                        <div>
                          <strong>{a.filename}</strong>
                          <small>
                            {documentLabels[a.type]} ·{" "}
                            {(a.size / 1024).toFixed(1)} KB ·{" "}
                            {dateTime(a.uploadedAt)}
                          </small>
                        </div>
                        <button
                          disabled={busy}
                          onClick={() => openFile(a, false)}
                        >
                          Visualizar
                        </button>
                        <button
                          disabled={busy}
                          onClick={() => openFile(a, true)}
                        >
                          Baixar
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
                {canEdit && (
                  <form className="attachment-form" onSubmit={upload}>
                    <label>
                      Tipo de documento
                      <select
                        value={type}
                        onChange={(e) =>
                          setType(e.target.value as DocumentType)
                        }
                      >
                        {Object.entries(documentLabels).map(
                          ([value, label]) => (
                            <option key={value} value={value}>
                              {label}
                            </option>
                          ),
                        )}
                      </select>
                    </label>
                    <label>
                      Arquivo
                      <input
                        ref={fileInput}
                        type="file"
                        required
                        accept={
                          type === "NOTA_FISCAL"
                            ? ".pdf"
                            : ".pdf,.png,.jpg,.jpeg"
                        }
                        onChange={(e) => {
                          const chosen = e.target.files?.[0];
                          if (chosen && chosen.size > 10 * 1024 * 1024) {
                            setError("O arquivo excede o limite de 10 MB.");
                            e.target.value = "";
                            setFile(undefined);
                          } else setFile(chosen);
                        }}
                      />
                    </label>
                    <small className="muted">
                      PDF, PNG ou JPEG, até 10 MB. Notas fiscais devem ser PDF.
                    </small>
                    <button className="admin-primary" disabled={busy || !file}>
                      Anexar documento
                    </button>
                  </form>
                )}
              </section>
              <section className="admin-card">
                <div className="card-heading">
                  <h2>Histórico de situações</h2>
                </div>
                {order.history.length === 0 ? (
                  <p className="section-padding muted">
                    O pedido ainda não teve alterações de situação.
                  </p>
                ) : (
                  <ol className="history-list">
                    {order.history.map((h) => (
                      <li key={h.id}>
                        <span className="history-dot" />
                        <div>
                          <strong>
                            {labels[h.previousStatus]} → {labels[h.newStatus]}
                          </strong>
                          <small>
                            {h.actorName} · {dateTime(h.changedAt)}
                          </small>
                        </div>
                      </li>
                    ))}
                  </ol>
                )}
              </section>
            </div>
            <aside>
              <section className="admin-card">
                <div className="card-heading">
                  <h2>Cliente</h2>
                </div>
                <div className="section-padding">
                  <strong>{order.customer.name}</strong>
                  <p>{order.customer.email}</p>
                  <h3>Endereço de entrega</h3>
                  <p>{order.deliveryAddress}</p>
                </div>
              </section>
              <section className="admin-card">
                <div className="card-heading">
                  <h2>Situação do pedido</h2>
                </div>
                <div className="section-padding">
                  <StatusBadge status={order.status} />
                  {canEdit ? (
                    order.allowedTransitions.length > 0 ? (
                      <form className="status-form" onSubmit={changeStatus}>
                        <label>
                          Próxima situação
                          <select
                            required
                            value={status}
                            onChange={(e) =>
                              setStatus(e.target.value as Status)
                            }
                          >
                            <option value="">Selecione</option>
                            {order.allowedTransitions.map((s) => (
                              <option key={s} value={s}>
                                {labels[s]}
                              </option>
                            ))}
                          </select>
                        </label>
                        {status === "EM_TRANSPORTE" && (
                          <p className="muted">
                            É necessário anexar uma nota fiscal em PDF antes de
                            enviar para transporte.
                          </p>
                        )}
                        <button
                          className="admin-primary"
                          disabled={busy || !status}
                        >
                          {busy ? "Aguarde…" : "Atualizar situação"}
                        </button>
                      </form>
                    ) : (
                      <p className="muted">
                        Este pedido está em uma situação final.
                      </p>
                    )
                  ) : (
                    <p className="muted">
                      Seu perfil permite apenas consultar os pedidos e
                      documentos.
                    </p>
                  )}
                </div>
              </section>
            </aside>
          </div>
        </>
      )}
      {preview && (
        <div className="preview-overlay">
          <section
            role="dialog"
            aria-modal="true"
            aria-label={`Visualizar ${preview.file.filename}`}
            className="preview-dialog"
            onKeyDown={(e) => {
              if (e.key === "Escape") setPreview(undefined);
            }}
          >
            <header>
              <h2>{preview.file.filename}</h2>
              <button autoFocus onClick={() => setPreview(undefined)}>
                Fechar
              </button>
            </header>
            {preview.file.contentType === "application/pdf" ? (
              <iframe title={preview.file.filename} src={preview.url} />
            ) : (
              <img alt={preview.file.filename} src={preview.url} />
            )}
          </section>
        </div>
      )}
    </>
  );
}
