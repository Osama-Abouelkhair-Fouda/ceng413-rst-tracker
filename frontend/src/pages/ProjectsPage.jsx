import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { describeError, projects } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { EmptyState, ErrorBanner, Field, Loading, Modal, PageHeader } from '../components/ui'

const BLANK = { name: '', key: '', description: '' }

export default function ProjectsPage() {
  const [includeArchived, setIncludeArchived] = useState(false)
  const fetcher = useCallback(() => projects.list(includeArchived), [includeArchived])
  const { data, error, loading, reload } = useResource(fetcher)

  const [form, setForm] = useState(null)
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState(null)

  const submit = (event) => {
    event.preventDefault()
    setSaving(true)
    setSaveError(null)
    const request = form.id
      ? projects.update(form.id, form)
      : projects.create(form)
    request
      .then(() => {
        setSaving(false)
        setForm(null)
        reload()
      })
      .catch((failure) => {
        setSaving(false)
        setSaveError(describeError(failure))
      })
  }

  const toggleArchived = (project) => {
    projects.setArchived(project.id, !project.archived).then(reload).catch(() => reload())
  }

  return (
    <>
      <PageHeader
        title="Projects"
        meta={
          <label className="checkline">
            <input
              type="checkbox"
              checked={includeArchived}
              onChange={(event) => setIncludeArchived(event.target.checked)}
            />
            Show archived
          </label>
        }
        actions={
          <button type="button" className="button" onClick={() => setForm({ ...BLANK })}>
            New project
          </button>
        }
      />

      <ErrorBanner message={error} onRetry={reload} />

      {loading && !data && <Loading what="projects" />}

      {data && data.length === 0 && (
        <EmptyState
          title="No projects yet"
          hint="A project holds your epics, requirements and sprints."
          action={
            <button type="button" className="button" onClick={() => setForm({ ...BLANK })}>
              Create the first one
            </button>
          }
        />
      )}

      {data && data.length > 0 && (
        <div className="card">
          <table className="table">
            <thead>
              <tr>
                <th>Key</th>
                <th>Name</th>
                <th>Epics</th>
                <th aria-label="Actions" />
              </tr>
            </thead>
            <tbody>
              {data.map((project) => (
                <tr key={project.id}>
                  <td><code>{project.key}</code></td>
                  <td>
                    <Link to={`/projects/${project.id}`} className="link-strong">
                      {project.name}
                    </Link>
                    {project.archived && <span className="badge badge--neutral spaced">Archived</span>}
                    {project.description && <p className="muted clamp">{project.description}</p>}
                  </td>
                  <td>{project.epicCount}</td>
                  <td className="row-actions">
                    <button
                      type="button"
                      className="button button--ghost"
                      onClick={() => setForm({ ...project })}
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      className="button button--ghost"
                      onClick={() => toggleArchived(project)}
                    >
                      {project.archived ? 'Restore' : 'Archive'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {form && (
        <Modal
          title={form.id ? 'Edit project' : 'New project'}
          onClose={() => setForm(null)}
          footer={
            <>
              <button type="button" className="button button--ghost" onClick={() => setForm(null)}>
                Cancel
              </button>
              <button type="submit" form="project-form" className="button" disabled={saving}>
                {saving ? 'Saving…' : 'Save'}
              </button>
            </>
          }
        >
          <form id="project-form" onSubmit={submit} className="form">
            <ErrorBanner message={saveError} />
            <Field label="Name">
              <input
                required
                maxLength={200}
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </Field>
            <Field label="Key" hint="Short code used as a prefix, for example RST.">
              <input
                required
                maxLength={20}
                value={form.key}
                onChange={(event) => setForm({ ...form, key: event.target.value })}
              />
            </Field>
            <Field label="Description">
              <textarea
                rows={3}
                maxLength={2000}
                value={form.description ?? ''}
                onChange={(event) => setForm({ ...form, description: event.target.value })}
              />
            </Field>
          </form>
        </Modal>
      )}
    </>
  )
}
