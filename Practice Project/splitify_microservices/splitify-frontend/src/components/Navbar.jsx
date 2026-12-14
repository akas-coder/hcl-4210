import { NavLink } from 'react-router-dom';

function Navbar() {
  return (
    <div className="navbar">
      <span className="brand">Splitify</span>
      <NavLink to="/" end>Groups</NavLink>
      <NavLink to="/users">Users</NavLink>
    </div>
  );
}

export default Navbar;
