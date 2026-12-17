import { Link, NavLink, Route, Routes } from 'react-router-dom';
import ListingsPage from './pages/ListingsPage';
import ListingPage from './pages/ListingPage';
import OwnerPage from './pages/OwnerPage';

export default function App() {
  return (
    <>
      <header className="topbar">
        <div className="container row between">
          <Link to="/" className="logo">Stay<span>Calendar</span></Link>
          <nav>
            <NavLink to="/" end>Объявления</NavLink>
            <NavLink to="/owner">Кабинет хозяина</NavLink>
          </nav>
        </div>
      </header>
      <main className="container">
        <Routes>
          <Route path="/" element={<ListingsPage />} />
          <Route path="/listings/:id" element={<ListingPage />} />
          <Route path="/owner" element={<OwnerPage />} />
        </Routes>
      </main>
    </>
  );
}
