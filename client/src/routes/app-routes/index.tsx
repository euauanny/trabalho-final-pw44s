import { AuthLayout } from "@/admin/auth-layout";
import { Navigate, Route, Routes } from "react-router-dom";
import { Layout } from "@/components/layout";
import { RequireAuth } from "@/components/require-auth";
import { HomePage } from "@/pages/home";
import { LoginPage } from "@/pages/login";
import { RegisterPage } from "@/pages/register";
import { ProductDetailPage } from "@/pages/product-detail";
import { CartPage } from "@/pages/cart";
import { CheckoutPage } from "@/pages/checkout";
import { OrdersPage } from "@/pages/orders";
import { AccountPage } from "@/pages/account";

import { AdminLayout } from "@/admin/layout";
import { DashboardPage } from "@/admin/dashboard";
import { AdminOrdersPage } from "@/admin/orders";
import { OrderDetailPage } from "@/admin/order-detail";
import { UsersPage } from "@/admin/users";

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>
      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="orders" element={<AdminOrdersPage />} />
        <Route path="orders/:id" element={<OrderDetailPage />} />
        <Route path="users" element={<UsersPage />} />
      </Route>
      <Route path="/" element={<Layout />}>
        {/* Rotas publicas: podem ser acessadas sem login. */}
        <Route index element={<Navigate to="/admin" replace />} />
        <Route path="store" element={<HomePage />} />
        <Route path="products/:id" element={<ProductDetailPage />} />

        {/* Rotas protegidas: RequireAuth redireciona para login se o usuario nao estiver autenticado. */}
        <Route element={<RequireAuth />}>
          <Route path="account" element={<AccountPage />} />
          <Route path="cart" element={<CartPage />} />
          <Route path="checkout" element={<CheckoutPage />} />
          <Route path="orders" element={<OrdersPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/admin" replace />} />
    </Routes>
  );
}
