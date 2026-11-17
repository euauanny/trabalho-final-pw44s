import { usePermissions } from "./use-permissions";
import {
  NavLink,
  Navigate,
  Outlet,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { useAuth } from "@/context/hooks/use-auth";

import "./admin.css";
export function AdminLayout() {
  const { authenticated, authenticatedUser, handleLogout, ready } = useAuth();
  const { isAdmin, hasAccess } = usePermissions();
  const location = useLocation();
  const navigate = useNavigate();
  if (!ready)
    return (
      <p className="admin-loading" role="status">
        Verificando sua sessão…
      </p>
    );
  if (!authenticated)
    return <Navigate to="/login" replace state={{ from: location }} />;
  if (!hasAccess)
    return (
      <main className="admin-loading">
        <h1>Acesso pendente</h1>
        <p>
          Aguarde a ativação e a atribuição de um perfil pelo administrador.
        </p>
        <button onClick={handleLogout}>Sair</button>
      </main>
    );
  return (
    <div className="admin-shell">
      <aside className="admin-sidebar">
        <NavLink className="admin-brand" to="/admin">
          <span className="brand-mark">P</span>
          <span>
            PinkChic<small>ADMINISTRAÇÃO</small>
          </span>
        </NavLink>
        <p className="nav-heading">GESTÃO DA LOJA</p>
        <nav aria-label="Administração">
          <NavLink end to="/admin">
            <i className="pi pi-chart-bar" />
            Visão geral
          </NavLink>
          <NavLink to="/admin/orders">
            <i className="pi pi-shopping-bag" />
            Pedidos
          </NavLink>
          {isAdmin && (
            <NavLink to="/admin/users">
              <i className="pi pi-users" />
              Usuários
            </NavLink>
          )}
        </nav>
        <div className="sidebar-footer">
          <span className="avatar">
            {authenticatedUser?.displayName.slice(0, 1).toUpperCase()}
          </span>
          <div>
            <strong>{authenticatedUser?.displayName}</strong>
            <small>
              {isAdmin
                ? "Administrador"
                : authenticatedUser?.authorities.some(
                      (a) => a.authority === "ROLE_OPERADOR",
                    )
                  ? "Operador"
                  : "Visualizador"}
            </small>
          </div>
          <button
            className="icon-button"
            title="Sair"
            aria-label="Sair da conta"
            onClick={() => {
              handleLogout();
              navigate("/login");
            }}
          >
            <i className="pi pi-sign-out" />
          </button>
        </div>
      </aside>
      <div className="admin-main">
        <header className="admin-topbar">
          <span>
            Área administrativa <span className="topbar-separator">/</span>{" "}
            {location.pathname.includes("users")
              ? "Usuários"
              : location.pathname.includes("orders")
                ? "Pedidos"
                : "Visão geral"}
          </span>
          <button
            className="icon-button"
            onClick={() => {
              handleLogout();
              navigate("/login");
            }}
          >
            <i className="pi pi-sign-out" /> Sair
          </button>
        </header>
        <main className="admin-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
