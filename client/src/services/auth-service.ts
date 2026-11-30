import type { IUserRegister, IUserLogin, IResponse } from "@/commons/types";
import { api, getApiError } from "@/lib/axios";


function signupErrorMessage(data: object): string {
  const body = data as { message?: string; validationErrors?: Record<string, string> };
  if (body?.validationErrors && Object.keys(body.validationErrors).length > 0) {
    const fields: Record<string, string> = { username: "Usuário", displayName: "Nome", email: "E-mail", password: "Senha" };
    return Object.entries(body.validationErrors)
      .map(([field, message]) => `${fields[field] || field}: ${message}`)
      .join("; ");
  }
  return body?.message || "Não foi possível cadastrar. Tente novamente.";
}

const signup = async (user: IUserRegister): Promise<IResponse> => {
  try {
    // Cadastra novo usuario no backend: POST /users.
    const data = await api.post("/users", user);
    return {
      status: 200,
      success: true,
      message: "Usuario cadastrado com sucesso",
      data: data.data,
    };
  } catch (error: unknown) {
    const err = getApiError(error);
    return {
      status: err.response?.status ?? 400,
      success: false,
      message: !err.response
        ? "Não foi possível conectar ao servidor. Verifique se o back-end está iniciado."
        : signupErrorMessage(err.response.data),
      data: err.response?.data,
    };
  }
};

const login = async (user: IUserLogin): Promise<IResponse> => {
  try {
    // Autentica usuario no backend: POST /login. A resposta traz token JWT e dados do usuario.
    const data = await api.post("/login", user);
    return {
      status: 200,
      success: true,
      message: "Login bem-sucedido",
      data: data.data,
    };
  } catch (error: unknown) {
    const err = getApiError(error);
    return {
      status: err.response?.status ?? 401,
      success: false,
      message: "Usuario ou senha invalidos",
      data: err.response?.data,
    };
  }
};

const AuthService = {
  signup,
  login,
};

export default AuthService;
