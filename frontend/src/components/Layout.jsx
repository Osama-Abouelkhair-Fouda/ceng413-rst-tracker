import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'

// The sidebar needs the current project, but routes like /requirements/:id
// do not carry it. Reading the path keeps the shell simple and avoids
// threading a context through every page.
function projectIdFromPath(pathname) {
  const match = pathname.match(/^\/projects\/(\d+)/)
  return match ? match[1] : null
}

export default function Layout() {
  const { pathname } = useLocation()
  const projectId = projectIdFromPath(pathname)

  return (
    <div className="shell">
      <header className="topbar">
        <Link to="/" className="topbar__brand">
          <span className="topbar__mark">RST</span>
          <div>
            <h1>RST Tracker</h1>
            <p className="topbar__sub">Requirements, sprints and tests</p>
          </div>
        </Link>
      </header>

      <div className="body">
        <nav className="sidebar" aria-label="Main">
          <NavLink to="/" end className="sidebar__link">
            Projects
          </NavLink>
          {projectId && (
            <>
              <p className="sidebar__section">This project</p>
              <NavLink to={`/projects/${projectId}`} end className="sidebar__link">
                Requirements
              </NavLink>
              <NavLink to={`/projects/${projectId}/sprints`} className="sidebar__link">
                Sprints
              </NavLink>
            </>
          )}
        </nav>

        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
