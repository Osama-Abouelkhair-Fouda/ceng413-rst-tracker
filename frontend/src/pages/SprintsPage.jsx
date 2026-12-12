import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { describeError, projects, sprints as sprintApi } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { RequirementStatusBadge, SprintStateBadge } from '../components/Badges'
import { EmptyState, ErrorBanner, Field, Loading, Modal, PageHeader } from '../components/ui'

const BLANK = { name: '', goal: '', startDate: '', endDate: '' }

export default function SprintsPage() {
  const { projectId } = useParams()

  const fetcher = useCallback(
    () =>
      Promise.all([
        sprintApi.listByProject(projectId),
        projects.requirements(projectId),
      ]).then(([sprints, requirements]) => ({
        data: { sprints: sprints.data, requirements: requirements.data },
      })),
    [projectId],
  )

  const { data, error, loading, reload } = useResource(fetcher)
  const [form, setForm] = useState(null)
  const [selected, setSelected] = useState(null)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState(null)

  const run = (request) => {
    setBusy(true)
    setActionError(null)
    request
      .then(() => {
        setBusy(false)
        setForm(null)
        reload()
      })
      .catch((failure) => {
        setBusy(false)
        setActionError(describeError(failure))
      })
  }

  const submit = (event) => {
    event.preventDefault()
    const body = {
      ...form,
      projectId: Number(projectId),
      startDate: form.startDate || null,
      endDate: form.endDate || null,
    }
    run(form.id ? sprintApi.update(form.id, body) : sprintApi.create(body))
  }

  if (loading && !data) return <Loading what="sprints" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  const { sprints, requirements } = data
  const active = selected ? sprints.find((sprint) => sprint.id === selected) : null
  const inSprint = active ? requirements.filter((item) => item.sprintId === active.id) : []
  const available = active ? requirements.filter((item) => item.sprintId == null) : []

  return (
    <>
      <PageHeader
        title="Sprints"
        actions={
          <button type="button" className="button" onClick={() => setForm({ ...BLANK })}>
            New sprint
          </button>
        }
      />

      <ErrorBanner message={actionError} />

      {sprints.length === 0 ? (
        <EmptyState
          title="No sprints yet"
          hint="A sprint collects the requirements you plan to verify together."
          action={
            <button type="button" className="button" onClick={() => setForm({ ...BLANK })}>
              Create a sprint
            </button>
          }
        />
      ) : (
        <div className="card">
          <table className="table">
            <thead>
              <tr>
                <th>Sprint</th>
                <th>State</th>
                <th>Dates</th>
                <th>Requirements</th>
                <th aria-label="Actions" />
              </tr>
            </thead>
            <tbody>
              {sprints.map((sprint) => (
                <tr key={sprint.id}>
                  <td>
                    <button
                      type="button"
                      className="link-strong as-button"
                      onClick={() => setSelected(selected === sprint.id ? null : sprint.id)}
                    >
                      {sprint.name}
                    </button>
                    {sprint.goal && <p className="muted clamp">{sprint.goal}</p>}
                  </td>
                  <td>
                    <select
                      value={sprint.state}
                      onChange={(event) => run(sprintApi.setState(sprint.id, event.target.value))}
                      disabled={busy}
                    >
                      <option value="PLANNED">Planned</option>
                      <option value="ACTIVE">Active</option>
                      <option value="COMPLETED">Completed</option>
                    </select>
                  </td>
                  <td className="muted">
                    {sprint.startDate ?? '—'} → {sprint.endDate ?? '—'}
                  </td>
                  <td>{sprint.requirementCount}</td>
                  <td className="row-actions">
                    <Link to={`/sprints/${sprint.id}/board`} className="button button--ghost">
                      Board
                    </Link>
                    <button
                      type="button"
                      className="button button--ghost"
                      onClick={() => setForm({ ...sprint })}
                    >
                      Edit
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {active && (
        <section className="card">
          <div className="card__head">
            <h2>{active.name} — contents</h2>
            <SprintStateBadge state={active.state} />
          </div>
          <div className="split split--even">
            <div className="pad">
              <p className="label">In this sprint</p>
              {inSprint.length === 0 && <p className="muted">Nothing added yet.</p>}
              {inSprint.map((requirement) => (
                <div className="pick" key={requirement.id}>
                  <span>
                    <code>{requirement.code}</code> {requirement.title}
                  </span>
                  <span className="row-actions">
                    <RequirementStatusBadge status={requirement.derivedStatus} />
                    <button
                      type="button"
                      className="button button--ghost"
                      disabled={busy}
                      onClick={() => run(sprintApi.removeRequirement(active.id, requirement.id))}
                    >
                      Remove
                    </button>
                  </span>
                </div>
              ))}
            </div>
            <div className="pad">
              <p className="label">Not in any sprint</p>
              {available.length === 0 && <p className="muted">Every requirement is assigned.</p>}
              {available.map((requirement) => (
                <div className="pick" key={requirement.id}>
                  <span>
                    <code>{requirement.code}</code> {requirement.title}
                  </span>
                  <button
                    type="button"
                    className="button button--ghost"
                    disabled={busy}
                    onClick={() => run(sprintApi.addRequirement(active.id, requirement.id))}
                  >
                    Add
                  </button>
                </div>
              ))}
            </div>
          </div>
        </section>
      )}

      {form && (
        <Modal
          title={form.id ? 'Edit sprint' : 'New sprint'}
          onClose={() => setForm(null)}
          footer={
            <>
              <button type="button" className="button button--ghost" onClick={() => setForm(null)}>
                Cancel
              </button>
              <button type="submit" form="sprint-form" className="button" disabled={busy}>
                {busy ? 'Saving…' : 'Save'}
              </button>
            </>
          }
        >
          <form id="sprint-form" className="form" onSubmit={submit}>
            <ErrorBanner message={actionError} />
            <Field label="Name">
              <input
                required
                maxLength={200}
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </Field>
            <Field label="Goal">
              <textarea
                rows={3}
                maxLength={2000}
                value={form.goal ?? ''}
                onChange={(event) => setForm({ ...form, goal: event.target.value })}
              />
            </Field>
            <div className="form-row">
              <Field label="Start date">
                <input
                  type="date"
                  value={form.startDate ?? ''}
                  onChange={(event) => setForm({ ...form, startDate: event.target.value })}
                />
              </Field>
              <Field label="End date">
                <input
                  type="date"
                  value={form.endDate ?? ''}
                  onChange={(event) => setForm({ ...form, endDate: event.target.value })}
                />
              </Field>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
