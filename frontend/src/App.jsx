import { BrowserRouter, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import BoardPage from './pages/BoardPage'
import ProjectPage from './pages/ProjectPage'
import ProjectsPage from './pages/ProjectsPage'
import RequirementPage from './pages/RequirementPage'
import RunPage from './pages/RunPage'
import SprintsPage from './pages/SprintsPage'
import TestCasePage from './pages/TestCasePage'
import './App.css'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<ProjectsPage />} />
          <Route path="projects/:projectId" element={<ProjectPage />} />
          <Route path="projects/:projectId/sprints" element={<SprintsPage />} />
          <Route path="sprints/:sprintId/board" element={<BoardPage />} />
          <Route path="requirements/:requirementId" element={<RequirementPage />} />
          <Route path="test-cases/:testCaseId" element={<TestCasePage />} />
          <Route path="runs/:runId" element={<RunPage />} />
          <Route path="*" element={<p className="pad">Page not found.</p>} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
