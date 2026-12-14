import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { describeError, epics as epicsApi, projects, requirements as reqApi } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { PriorityBadge, RequirementStatusBadge } from '../components/Badges'
import { EmptyState, ErrorBanner, Field, Loading, Modal, PageHeader } from '../components/ui'

const BLANK_EPIC = { title: '', description: '', priority: 'MEDIUM' }
const BLANK_REQ = { code: '', title: '', description: '', acceptanceCriteria: '' }

const STATUS_FILTERS = [
  { value: '', label: 'All statuses' },
  { value: 'VERIFIED', label: 'Verified' },
  { value: 'FAILED', label: 'Failed' },
  { value: 'WAITING_FOR_TESTS', label: 'Waiting for tests' },
]

export default function ProjectPage() {
  const { projectId } = useParams()
  const [statusFilter, setStatusFilter] = useState('')

  const fetcher = useCallback(
    () =>
      Promise.all([
        projects.get(projectId),
        epicsApi.listByProject(projectId),
        projects.requirements(projectId),
      ]).then(([project, epicList, requirementList]) => ({
        data: {
          project: project.data,
          epics: epicList.data,
          requirements: requirementList.data,
        },
      })),
    [projectId],
  )

  const { data, error, loading, reload } = useResource(fetcher)

  const [epicForm, setEpicForm] = useState(null)
  const [reqForm, setReqForm] = useState(null)
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState(null)

  const save = (request) => {
    setSaving(true)
    setSaveError(null)
    request
      .then(() => {
        setSaving(false)
        setEpicForm(null)
        setReqForm(null)
        reload()
      })
      .catch((failure) => {
        setSaving(false)
        setSaveError(describeError(failure))
      })
  }

  const submitEpic = (event) => {
    event.preventDefault()
    const body = { ...epicForm, projectId: Number(projectId) }
    save(epicForm.id ? epicsApi.update(epicForm.id, body) : epicsApi.create(body))
  }

  const toggleRequirementArchived = (requirement) => {
    setSaveError(null)
    reqApi
      .setArchived(requirement.id, !requirement.archived)
      .then(reload)
      .catch((failure) => setSaveError(describeError(failure)))
  }

  const submitRequirement = (event) => {
    event.preventDefault()
    const body = { ...reqForm, epicId: reqForm.epicId }
    save(reqForm.id ? reqApi.update(reqForm.id, body) : reqApi.create(body))
  }

  if (loading && !data) return <Loading what="this project" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  const { project, epics, requirements } = data
  const visible = statusFilter
    ? requirements.filter((item) => item.derivedStatus === statusFilter)
    : requirements

  return (
    <>
      <PageHeader
        eyebrow={project.key}
        title={project.name}
        meta={project.description && <p className="muted">{project.description}</p>}
        actions={
          <>
            <Link to={`/projects/${projectId}/sprints`} className="button button--ghost">
              Sprints
            </Link>
            <button type="button" className="button" onClick={() => setEpicForm({ ...BLANK_EPIC })}>
              New epic
            </button>
          </>
        }
      />

      <ErrorBanner message={error} onRetry={reload} />

      <div className="toolbar">
        <label className="checkline">
          Filter
          <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            {STATUS_FILTERS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </label>
        <span className="muted">
          {visible.length} of {requirements.length} requirements
        </span>
      </div>

      {epics.length === 0 && (
        <EmptyState
          title="No epics yet"
          hint="Epics group the requirements under a theme."
          action={
            <button type="button" className="button" onClick={() => setEpicForm({ ...BLANK_EPIC })}>
              Create an epic
            </button>
          }
        />
      )}

      {epics.map((epic) => {
        const rows = visible.filter((item) => item.epicId === epic.id)
        return (
          <section className="card epic" key={epic.id}>
            <div className="card__head">
              <div className="epic__title">
                <h2>{epic.title}</h2>
                <PriorityBadge priority={epic.priority} />
                {epic.archived && <span className="badge badge--neutral">Archived</span>}
              </div>
              <div className="row-actions">
                <button
                  type="button"
                  className="button button--ghost"
                  onClick={() => setEpicForm({ ...epic })}
                >
                  Edit
                </button>
                <button
                  type="button"
                  className="button button--ghost"
                  onClick={() => setReqForm({ ...BLANK_REQ, epicId: epic.id })}
                >
                  Add requirement
                </button>
              </div>
            </div>

            {epic.description && <p className="muted pad">{epic.description}</p>}

            {rows.length === 0 ? (
              <p className="muted pad">
                {requirements.some((item) => item.epicId === epic.id)
                  ? 'No requirements match this filter.'
                  : 'No requirements in this epic yet.'}
              </p>
            ) : (
              <table className="table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Requirement</th>
                    <th>Status</th>
                    <th>Tests</th>
                    <th>Sprint</th>
                    <th aria-label="Actions" />
                  </tr>
                </thead>
                <tbody>
                  {rows.map((requirement) => (
                    <tr key={requirement.id}>
                      <td><code>{requirement.code}</code></td>
                      <td>
                        <Link to={`/requirements/${requirement.id}`} className="link-strong">
                          {requirement.title}
                        </Link>
                      </td>
                      <td>
                        <RequirementStatusBadge status={requirement.derivedStatus} />
                        {requirement.archived && (
                          <span className="badge badge--neutral spaced">Archived</span>
                        )}
                      </td>
                      <td>{requirement.testCaseCount}</td>
                      <td className="muted">{requirement.sprintName ?? '—'}</td>
                      <td className="row-actions">
                        <button
                          type="button"
                          className="button button--ghost"
                          onClick={() => setReqForm({ ...requirement })}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="button button--ghost"
                          onClick={() => toggleRequirementArchived(requirement)}
                        >
                          {requirement.archived ? 'Restore' : 'Archive'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        )
      })}

      {epicForm && (
        <Modal
          title={epicForm.id ? 'Edit epic' : 'New epic'}
          onClose={() => setEpicForm(null)}
          footer={
            <>
              <button type="button" className="button button--ghost" onClick={() => setEpicForm(null)}>
                Cancel
              </button>
              <button type="submit" form="epic-form" className="button" disabled={saving}>
                {saving ? 'Saving…' : 'Save'}
              </button>
            </>
          }
        >
          <form id="epic-form" className="form" onSubmit={submitEpic}>
            <ErrorBanner message={saveError} />
            <Field label="Title">
              <input
                required
                maxLength={200}
                value={epicForm.title}
                onChange={(event) => setEpicForm({ ...epicForm, title: event.target.value })}
              />
            </Field>
            <Field label="Priority">
              <select
                value={epicForm.priority}
                onChange={(event) => setEpicForm({ ...epicForm, priority: event.target.value })}
              >
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </Field>
            <Field label="Description">
              <textarea
                rows={3}
                maxLength={2000}
                value={epicForm.description ?? ''}
                onChange={(event) => setEpicForm({ ...epicForm, description: event.target.value })}
              />
            </Field>
          </form>
        </Modal>
      )}

      {reqForm && (
        <Modal
          title={reqForm.id ? 'Edit requirement' : 'New requirement'}
          onClose={() => setReqForm(null)}
          footer={
            <>
              <button type="button" className="button button--ghost" onClick={() => setReqForm(null)}>
                Cancel
              </button>
              <button type="submit" form="req-form" className="button" disabled={saving}>
                {saving ? 'Saving…' : 'Save'}
              </button>
            </>
          }
        >
          <form id="req-form" className="form" onSubmit={submitRequirement}>
            <ErrorBanner message={saveError} />
            <Field label="Code" hint="For example FR-01.">
              <input
                required
                maxLength={30}
                value={reqForm.code}
                onChange={(event) => setReqForm({ ...reqForm, code: event.target.value })}
              />
            </Field>
            <Field label="Title">
              <input
                required
                maxLength={300}
                value={reqForm.title}
                onChange={(event) => setReqForm({ ...reqForm, title: event.target.value })}
              />
            </Field>
            <Field label="Description">
              <textarea
                rows={3}
                maxLength={4000}
                value={reqForm.description ?? ''}
                onChange={(event) => setReqForm({ ...reqForm, description: event.target.value })}
              />
            </Field>
            <Field label="Acceptance criteria">
              <textarea
                rows={4}
                maxLength={4000}
                value={reqForm.acceptanceCriteria ?? ''}
                onChange={(event) =>
                  setReqForm({ ...reqForm, acceptanceCriteria: event.target.value })
                }
              />
            </Field>
          </form>
        </Modal>
      )}
    </>
  )
}
