import React from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth";
import { Layout } from "./components/Layout";
import { LoginPage } from "./pages/LoginPage";
import { DashboardPage } from "./pages/DashboardPage";
import { LotsPage } from "./pages/LotsPage";
import { LotDetailPage } from "./pages/LotDetailPage";
import { WaferDetailPage } from "./pages/WaferDetailPage";
import { InspectionsPage } from "./pages/InspectionsPage";
import { YieldPage } from "./pages/YieldPage";
import { EquipmentPage } from "./pages/EquipmentPage";
import { QualityPage } from "./pages/QualityPage";
import { RecommendationsPage } from "./pages/RecommendationsPage";
import { AdminPage } from "./pages/AdminPage";

function Protected({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="center-page"><div className="spinner" /> <span>Loading…</span></div>;
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<Protected><Layout /></Protected>}>
        <Route index element={<DashboardPage />} />
        <Route path="lots" element={<LotsPage />} />
        <Route path="lots/:id" element={<LotDetailPage />} />
        <Route path="wafers/:id" element={<WaferDetailPage />} />
        <Route path="inspections" element={<InspectionsPage />} />
        <Route path="yield" element={<YieldPage />} />
        <Route path="equipment" element={<EquipmentPage />} />
        <Route path="quality" element={<QualityPage />} />
        <Route path="recommendations" element={<RecommendationsPage />} />
        <Route path="admin" element={<AdminPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
