import { Routes, Route, Navigate } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'

import RestaurantListPage from './pages/RestaurantListPage.jsx'
import RestaurantDetailPage from './pages/RestaurantDetailPage.jsx'
import CartPage from './pages/CartPage.jsx'
import CheckoutPage from './pages/CheckoutPage.jsx'
import MyOrdersPage from './pages/MyOrdersPage.jsx'
import OrderDetailPage from './pages/OrderDetailPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import OwnerDashboardPage from './pages/OwnerDashboardPage.jsx'
import RiderDashboardPage from './pages/RiderDashboardPage.jsx'
import AdminDashboardPage from './pages/AdminDashboardPage.jsx'
import ServiceInspectorPage from './pages/ServiceInspectorPage.jsx'
import { EmptyState } from './components/ui.jsx'

/**
 * The route table of the client.
 *
 * Public routes mirror the public routes of the API gateway: browsing restaurants
 * and reading reviews needs no account, everything else does.
 */
export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        {/* public */}
        <Route index element={<RestaurantListPage />} />
        <Route path="restaurants/:id" element={<RestaurantDetailPage />} />
        <Route path="cart" element={<CartPage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="inspector" element={<ServiceInspectorPage />} />

        {/* customers */}
        <Route
          path="checkout"
          element={
            <ProtectedRoute roles={['CUSTOMER', 'ADMIN']}>
              <CheckoutPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="orders"
          element={
            <ProtectedRoute roles={['CUSTOMER', 'ADMIN']}>
              <MyOrdersPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="orders/:id"
          element={
            <ProtectedRoute>
              <OrderDetailPage />
            </ProtectedRoute>
          }
        />

        {/* staff */}
        <Route
          path="owner"
          element={
            <ProtectedRoute roles={['RESTAURANT_OWNER', 'ADMIN']}>
              <OwnerDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="rider"
          element={
            <ProtectedRoute roles={['RIDER', 'ADMIN']}>
              <RiderDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="admin"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <AdminDashboardPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="*"
          element={<EmptyState title="Page not found">That address does not exist.</EmptyState>}
        />
      </Route>
    </Routes>
  )
}
