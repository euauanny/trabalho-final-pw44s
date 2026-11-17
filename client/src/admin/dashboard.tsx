import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { adminApi, errorMessage } from "./api";
import { statuses, labels, money } from "./types";
import type { Dashboard } from "./types";
import { ErrorNotice } from "./shared";
export function DashboardPage() {
  const [data, setData] = useState<Dashboard>();
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let alive = true;
    adminApi
      .dashboard()
      .then((d) => {
        if (alive) {
          setData(d);
          setError("");
        }
      })
      .catch((e) => {
        if (alive) setError(errorMessage(e));
      });
    return () => {
      alive = false;
    };
  }, [retry]);
  const max = Math.max(1, ...(data?.monthlySales.map((m) => m.total) || []));
  return (
    <>
      <div className="admin-page-heading">
        <div>
          <p className="admin-eyebrow">PAINEL ADMINISTRATIVO</p>
          <h1>Visão geral</h1>
          <p>Acompanhe os pedidos e as vendas da sua loja.</p>
        </div>
        <Link className="admin-primary" to="/admin/orders">
          Ver pedidos <i className="pi pi-arrow-right" />
        </Link>
      </div>
      <ErrorNotice message={error} />
      {error && (
        <button onClick={() => setRetry((v) => v + 1)}>Tentar novamente</button>
      )}
      {!data && !error && <p role="status">Carregando indicadores…</p>}
      {data && (
        <>
          <section className="metrics-grid" aria-label="Pedidos por situação">
            {statuses.map((s, i) => (
              <Link
                to={`/admin/orders?status=${s}`}
                className="metric-card"
                key={s}
              >
                <span className={`metric-icon metric-${i}`}>
                  <i
                    className={`pi ${["pi-clock", "pi-wallet", "pi-box", "pi-truck", "pi-check-circle", "pi-times-circle"][i]}`}
                  />
                </span>
                <span>{labels[s]}</span>
                <strong>{data.counts[s]}</strong>
                <small>pedido(s)</small>
              </Link>
            ))}
          </section>
          <section className="admin-card chart-card">
            <div className="card-heading">
              <div>
                <h2>Vendas nos últimos 12 meses</h2>
                <p>
                  Valor dos pedidos pagos, em separação, em transporte e
                  entregues.
                </p>
              </div>
              <strong className="sales-total">
                {money(data.monthlySales.reduce((s, m) => s + m.total, 0))}
              </strong>
            </div>
            <div
              className="sales-chart"
              role="img"
              aria-label="Gráfico de vendas mensais. Valores disponíveis na tabela abaixo."
            >
              {data.monthlySales.map((m) => (
                <div className="chart-column" key={m.month}>
                  <div className="bar-track">
                    <div
                      className="sales-bar"
                      style={{ height: `${(m.total / max) * 100}%` }}
                      title={`${m.month}: ${money(m.total)}`}
                    />
                  </div>
                  <span>
                    {new Date(`${m.month}-01T12:00:00`).toLocaleDateString(
                      "pt-BR",
                      { month: "short" },
                    )}
                  </span>
                </div>
              ))}
            </div>
            <details className="chart-values">
              <summary>Consultar valores por mês</summary>
              <table>
                <thead>
                  <tr>
                    <th>Mês</th>
                    <th>Vendas</th>
                  </tr>
                </thead>
                <tbody>
                  {data.monthlySales.map((m) => (
                    <tr key={m.month}>
                      <td>{m.month.split("-").reverse().join("/")}</td>
                      <td>{money(m.total)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </details>
          </section>
        </>
      )}
    </>
  );
}
