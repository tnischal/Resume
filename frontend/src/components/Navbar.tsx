import { Link, NavLink } from 'react-router-dom'
import { profile } from '../data/resume'
import ThemeToggle from './ThemeToggle'

export default function Navbar() {
  return (
    <header className="nav">
      <div className="container nav-inner">
        <Link to="/" className="brand" aria-label="Home">
          <span className="brand-mark">NT</span>
          <span>{profile.name}</span>
        </Link>
        <nav className="nav-links">
          <NavLink to="/" end className="nav-link hide-sm">Resume</NavLink>
          <a href={profile.linkedin} target="_blank" rel="noreferrer" className="nav-link hide-sm">LinkedIn</a>
          <NavLink to="/projects" className="nav-cta">
            <span className="pulse" /> AI Projects
          </NavLink>
          <ThemeToggle />
        </nav>
      </div>
    </header>
  )
}
