import { useAuth } from "@/context/hooks/use-auth";
export function usePermissions() {
  const { authenticatedUser } = useAuth();
  const roles = authenticatedUser?.authorities.map((a) => a.authority) || [];
  return {
    isAdmin: roles.includes("ROLE_ADMIN"),
    canEdit: roles.includes("ROLE_ADMIN") || roles.includes("ROLE_OPERADOR"),
    hasAccess: roles.some((r) =>
      ["ROLE_ADMIN", "ROLE_OPERADOR", "ROLE_VISUALIZADOR"].includes(r),
    ),
  };
}
