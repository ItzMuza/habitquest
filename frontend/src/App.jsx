import { Navigate, Outlet, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth';
import Nav from './components/Nav';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import Library from './pages/Library';
import Quiz from './pages/Quiz';
import Profile from './pages/Profile';
import Achievements from './pages/Achievements';
import Feed from './pages/Feed';
import Admin from './pages/Admin';
import Inventory from './pages/Inventory';
import Arena from './pages/Arena';
import DuelPage from './pages/DuelPage';
import DuelPlay from './pages/DuelPlay';

/** Pages for logged-in users: top navigation + the page itself. */
function Protected() {
  const { user, loading } = useAuth();
  if (loading) return <div className="splash">Loading your quest…</div>;
  if (!user) return <Navigate to="/login" replace />;
  return (
    <>
      <Nav />
      <main className="page">
        <Outlet />
      </main>
    </>
  );
}

export default function App() {
  const { user, loading } = useAuth();
  if (loading) return <div className="splash">Loading your quest…</div>;

  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to="/dashboard" replace /> : <Login />} />
      <Route path="/register" element={user ? <Navigate to="/dashboard" replace /> : <Register />} />
      <Route element={<Protected />}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/library" element={<Library />} />
        <Route path="/library/:id/quiz" element={<Quiz />} />
        <Route path="/profile" element={<Profile />} />
        <Route path="/achievements" element={<Achievements />} />
        <Route path="/arena" element={<Arena />} />
        <Route path="/arena/:id" element={<DuelPage />} />
        <Route path="/arena/:id/play" element={<DuelPlay />} />
        <Route path="/inventory" element={<Inventory />} />
        <Route path="/feed" element={<Feed />} />
        <Route path="/admin" element={<Admin />} />
      </Route>
      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
