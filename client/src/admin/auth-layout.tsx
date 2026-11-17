import { Link, Outlet } from "react-router-dom";
import "./admin.css";
export function AuthLayout() {
  return (
    <div className="admin-auth-shell">
      <header>
        <Link to="/login">
          <strong>PinkChic</strong>
          <span>Área administrativa</span>
        </Link>
      </header>
      <main>
        <Outlet />
      </main>
      <footer>Projeto acadêmico · Programação para Web · PW45S</footer>
    </div>
  );
}
