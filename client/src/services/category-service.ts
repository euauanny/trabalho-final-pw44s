import type { IResponse } from "@/commons/types";
import { api, getApiError } from "@/lib/axios";

const findAll = async (): Promise<IResponse> => {
  try {
    // Busca todas as categorias para montar o filtro da Home.
    const data = await api.get("/categories");
    return {
      status: 200,
      success: true,
      message: "Lista de categorias carregada com sucesso",
      data: data.data,
    };
  } catch (error: unknown) {
    const err = getApiError(error);
    return {
      status: err.response?.status,
      success: false,
      message: "Falha ao carregar a lista de categorias",
      data: err.response?.data,
    };
  }
};

const CategoryService = {
  findAll,
};

export default CategoryService;
