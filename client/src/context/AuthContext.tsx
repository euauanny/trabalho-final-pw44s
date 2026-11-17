import { createContext, useEffect, useState } from "react";
import type { ReactNode } from "react";
import type {
  AuthenticatedUser,
  AuthenticationResponse,
} from "@/commons/types";
import { api } from "@/lib/axios";

interface AuthContextType {
  authenticated: boolean;
  ready: boolean;
  authenticatedUser?: AuthenticatedUser;
  handleLogin: (
    authenticationResponse: AuthenticationResponse,
  ) => Promise<void>;
  handleLogout: () => void;
}

interface AuthProviderProps {
  children: ReactNode;
}

const AuthContext = createContext({} as AuthContextType);

export const AuthProvider = ({ children }: AuthProviderProps) => {
  // Estado global que informa se existe usuario logado e quais sao os dados dele.
  const [ready, setReady] = useState(false);
  const [authenticated, setAuthenticated] = useState(false);
  const [authenticatedUser, setAuthenticatedUser] =
    useState<AuthenticatedUser>();

  useEffect(() => {
    let alive = true;
    const restore = async () => {
      try {
        const storedToken = localStorage.getItem("token");
        if (storedToken) {
          api.defaults.headers.common.Authorization = `Bearer ${JSON.parse(storedToken)}`;
          const response = await api.get<AuthenticatedUser>("/auth/session");
          if (alive) {
            setAuthenticatedUser(response.data);
            setAuthenticated(true);
            localStorage.setItem("user", JSON.stringify(response.data));
          }
        }
      } catch {
        localStorage.removeItem("token");
        localStorage.removeItem("user");
        delete api.defaults.headers.common.Authorization;
      } finally {
        if (alive) setReady(true);
      }
    };
    void restore();
    const expired = () => {
      setAuthenticated(false);
      setAuthenticatedUser(undefined);
    };
    window.addEventListener("auth-session-expired", expired);
    return () => {
      alive = false;
      window.removeEventListener("auth-session-expired", expired);
    };
  }, []);

  const handleLogin = async (
    authenticationResponse: AuthenticationResponse,
  ) => {
    // Salva token e usuario para manter a sessao mesmo apos atualizar a pagina.
    localStorage.setItem("token", JSON.stringify(authenticationResponse.token));
    localStorage.setItem("user", JSON.stringify(authenticationResponse.user));
    api.defaults.headers.common.Authorization = `Bearer ${authenticationResponse.token}`;

    setAuthenticatedUser(authenticationResponse.user);
    setAuthenticated(true);
  };

  const handleLogout = () => {
    // Remove dados da sessao e limpa o header Authorization das proximas requisicoes.
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    api.defaults.headers.common.Authorization = "";

    setAuthenticated(false);
    setAuthenticatedUser(undefined);
  };

  return (
    <AuthContext.Provider
      value={{
        authenticated,
        ready,
        authenticatedUser,
        handleLogin,
        handleLogout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export { AuthContext };
