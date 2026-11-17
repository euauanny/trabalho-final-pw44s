import { useRemote } from "./use-remote";
import { usePermissions } from "./use-permissions";
import { useCallback, useState } from "react";
import { adminApi, errorMessage } from "./api";
import type { AdminUser, Role } from "./types";
import { ErrorNotice, Pagination } from "./shared";
function UserRow({ user, onSaved }: { user: AdminUser; onSaved: () => void }) {
  const [role, setRole] = useState<Role | "">(user.role || "");
  const [active, setActive] = useState(user.active);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  async function save() {
    if (!role) {
      setError("Selecione um perfil.");
      return;
    }
    setSaving(true);
    setError("");
    try {
      await adminApi.access(user.id, active, role);
      onSaved();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setSaving(false);
    }
  }
  return (
    <tr>
      <td>
        <strong>{user.displayName}</strong>
        <small>@{user.username}</small>
      </td>
      <td>{user.email}</td>
      <td>
        <select
          aria-label={`Perfil de ${user.username}`}
          value={role}
          onChange={(e) => setRole(e.target.value as Role)}
        >
          <option value="" disabled>
            Sem perfil
          </option>
          <option value="ADMIN">Administrador</option>
          <option value="OPERADOR">Operador</option>
          <option value="VISUALIZADOR">Visualizador</option>
        </select>
      </td>
      <td>
        <label className="checkbox-label">
          <input
            type="checkbox"
            checked={active}
            onChange={(e) => setActive(e.target.checked)}
          />{" "}
          {active ? "Ativo" : "Inativo"}
        </label>
      </td>
      <td>
        <button
          disabled={
            saving || !role || (role === user.role && active === user.active)
          }
          onClick={save}
        >
          {saving ? "Salvando…" : "Salvar acesso"}
        </button>
        {error && (
          <small className="row-error" role="alert">
            {error}
          </small>
        )}
      </td>
    </tr>
  );
}
export function UsersPage() {
  const { isAdmin } = usePermissions();
  const [page, setPage] = useState(0);
  const [refresh, setRefresh] = useState(0);
  const [saved, setSaved] = useState(false);
  const load = useCallback(
    () =>
      isAdmin
        ? adminApi.users(page)
        : Promise.reject(new Error("Acesso restrito.")),
    [page, isAdmin],
  );
  const { data, error, loading } = useRemote(`${page}:${refresh}`, load);
  if (!isAdmin)
    return (
      <>
        <h1>Acesso restrito</h1>
        <p>Somente administradores podem gerenciar usuários.</p>
      </>
    );
  return (
    <>
      <div className="admin-page-heading">
        <div>
          <p className="admin-eyebrow">CONTROLE DE ACESSO</p>
          <h1>Usuários</h1>
          <p>
            Atribua um perfil e ative as novas contas para liberar o acesso.
          </p>
        </div>
      </div>
      <ErrorNotice message={error} />
      {error && (
        <button onClick={() => setRefresh((v) => v + 1)}>
          Tentar novamente
        </button>
      )}
      {saved && (
        <p className="admin-success" role="status">
          Acesso atualizado com sucesso.
        </p>
      )}
      <section className="admin-card">
        <div className="card-heading">
          <h2>Contas cadastradas</h2>
          <span className="muted">Acesso exclusivo do administrador</span>
        </div>
        {loading ? (
          <p className="empty-state" role="status">
            Carregando usuários…
          </p>
        ) : (
          !error &&
          data && (
            <>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>Usuário</th>
                      <th>E-mail</th>
                      <th>Perfil</th>
                      <th>Situação</th>
                      <th>Ação</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.content.map((u) => (
                      <UserRow
                        key={`${u.id}-${u.role}-${u.active}`}
                        user={u}
                        onSaved={() => {
                          setSaved(true);
                          setRefresh((v) => v + 1);
                        }}
                      />
                    ))}
                  </tbody>
                </table>
              </div>
              {data.content.length === 0 && (
                <p className="empty-state">Nenhuma conta encontrada.</p>
              )}
              <Pagination
                page={data.number}
                totalPages={data.totalPages}
                totalElements={data.totalElements}
                onChange={setPage}
              />
            </>
          )
        )}
      </section>
    </>
  );
}
