import { useEffect, useState } from "react";
import { errorMessage } from "./api";
// A chave identifica a consulta. Uma resposta antiga nunca substitui a pagina atual.
export function useRemote<T>(key: string, load: () => Promise<T>) {
  const [result, setResult] = useState<{
    key: string;
    data?: T;
    error?: string;
  }>();
  useEffect(() => {
    let active = true;
    load()
      .then((data) => {
        if (active) setResult({ key, data });
      })
      .catch((error) => {
        if (active) setResult({ key, error: errorMessage(error) });
      });
    return () => {
      active = false;
    };
  }, [key, load]);
  return {
    data: result?.key === key ? result.data : undefined,
    error: result?.key === key ? result.error || "" : "",
    loading: result?.key !== key,
    setData: (data: T) => setResult({ key, data }),
  };
}
