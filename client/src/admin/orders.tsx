import { useCallback, useState } from "react";
import type { FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { adminApi } from "./api";
import { useRemote } from "./use-remote";
import { statuses, labels, money, dateTime } from "./types";

import { ErrorNotice, Pagination, StatusBadge } from "./shared";
export function AdminOrdersPage() {
  const [params, setParams] = useSearchParams();
  const [status, setStatus] = useState(params.get("status") || "");
  const [client, setClient] = useState(params.get("client") || "");
  const [start, setStart] = useState(params.get("start") || "");
  const [end, setEnd] = useState(params.get("end") || "");
  const [retry, setRetry] = useState(0);
  const query = params.toString();
  const load = useCallback(
    () => adminApi.orders(Object.fromEntries(new URLSearchParams(query))),
    [query],
  );
  const { data, error, loading } = useRemote(`${query}:${retry}`, load);
  function filter(event: FormEvent) {
    event.preventDefault();
    const next = new URLSearchParams();
    for (const [key, value] of Object.entries({ status, client, start, end }))
      if (value) next.set(key, value);
    next.set("sort", params.get("sort") || "date");
    next.set("direction", params.get("direction") || "desc");
    setParams(next);
  }
  function update(key: string, value: string) {
    const next = new URLSearchParams(params);
    next.set(key, value);
    if (key !== "page") next.set("page", "0");
    setParams(next);
  }
  return (
    <>
      <div className="admin-page-heading">
        <div>
          <p className="admin-eyebrow">GESTÃO DA LOJA</p>
          <h1>Pedidos</h1>
          <p>Consulte e acompanhe cada etapa dos pedidos.</p>
        </div>
      </div>
      <form className="admin-card filters" onSubmit={filter}>
        <label>
          Situação
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">Todas as situações</option>
            {statuses.map((s) => (
              <option key={s} value={s}>
                {labels[s]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Cliente
          <input
            value={client}
            maxLength={100}
            onChange={(e) => setClient(e.target.value)}
            placeholder="Nome ou e-mail"
          />
        </label>
        <label>
          Data inicial
          <input
            type="date"
            value={start}
            onChange={(e) => setStart(e.target.value)}
          />
        </label>
        <label>
          Data final
          <input
            type="date"
            value={end}
            min={start}
            onChange={(e) => setEnd(e.target.value)}
          />
        </label>
        <button className="admin-primary" type="submit">
          Filtrar
        </button>
        <button
          type="button"
          onClick={() => {
            setStatus("");
            setClient("");
            setStart("");
            setEnd("");
            setParams({});
          }}
        >
          Limpar
        </button>
      </form>
      <ErrorNotice message={error} />
      {error && (
        <button onClick={() => setRetry((v) => v + 1)}>Tentar novamente</button>
      )}
      <section className="admin-card">
        <div className="card-heading">
          <h2>Todos os pedidos</h2>
          <div className="sort-controls">
            <label>
              Ordenar por
              <select
                value={params.get("sort") || "date"}
                onChange={(e) => update("sort", e.target.value)}
              >
                <option value="date">Data</option>
                <option value="id">Número</option>
                <option value="total">Valor</option>
                <option value="status">Situação</option>
              </select>
            </label>
            <label>
              Ordem
              <select
                value={params.get("direction") || "desc"}
                onChange={(e) => update("direction", e.target.value)}
              >
                <option value="desc">Decrescente</option>
                <option value="asc">Crescente</option>
              </select>
            </label>
          </div>
        </div>
        {loading ? (
          <p className="empty-state" role="status">
            Carregando pedidos…
          </p>
        ) : (
          !error &&
          data && (
            <>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>Pedido</th>
                      <th>Cliente</th>
                      <th>Data</th>
                      <th>Situação</th>
                      <th>Valor</th>
                      <th>
                        <span className="sr-only">Ação</span>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.content.map((o) => (
                      <tr key={o.id}>
                        <td>
                          <strong>#{o.id}</strong>
                        </td>
                        <td>
                          {o.customer.name}
                          <small>{o.customer.email}</small>
                        </td>
                        <td>{dateTime(o.date)}</td>
                        <td>
                          <StatusBadge status={o.status} />
                        </td>
                        <td className="nowrap">{money(o.total)}</td>
                        <td>
                          <Link
                            className="admin-text-link"
                            to={`/admin/orders/${o.id}`}
                          >
                            Detalhes <i className="pi pi-arrow-right" />
                          </Link>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {data.content.length === 0 && (
                <p className="empty-state">
                  Nenhum pedido encontrado para esses filtros.
                </p>
              )}
              <Pagination
                page={data.number}
                totalPages={data.totalPages}
                totalElements={data.totalElements}
                onChange={(page) => update("page", String(page))}
              />
            </>
          )
        )}
      </section>
    </>
  );
}
