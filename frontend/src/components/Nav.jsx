import { NavLink, Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth';
import Icon from './Icon';

const links = [
  ['/dashboard', 'Dashboard', 'grid'],
  ['/library', 'Library', 'book'],
  ['/arena', 'Arena', 'sword'],
  ['/feed', 'Feed', 'message'],
  ['/profile', 'Profile', 'user'],
];

export default function Nav() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const onLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <header className="nav">
      <Link className="brand" to="/dashboard">
        <span className="brand-mark"><Icon name="star" /></span>
        <span>HabitQuest</span>
      </Link>
      <nav className="nav-links">
        {links.map(([to, label, icon]) => (
          <NavLink key={to} to={to} className={({ isActive }) => (isActive ? 'active' : '')}>
            <Icon name={icon} />{label}
          </NavLink>
        ))}
        {user.role === 'ADMIN' && (
          <NavLink to="/admin" className={({ isActive }) => (isActive ? 'active' : '')}>
            <Icon name="lock" />Admin
          </NavLink>
        )}
      </nav>
      <div className="nav-right">
        <Link to="/achievements" className="bell" title="Achievements"><Icon name="bell" /></Link>
        <Link to="/profile" className="avatar" title={user.username}>{user.initials}</Link>
        <button className="linkbtn" onClick={onLogout}>Log out</button>
      </div>
    </header>
  );
}
