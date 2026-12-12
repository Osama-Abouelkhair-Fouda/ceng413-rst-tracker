import { useCallback, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { describeError, requirements as reqApi, testCases as tcApi } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { RequirementStatusBadge, TestCaseStatusBadge } from '../components/Badges'
import { EmptyState, ErrorBanner, Field, Loading, Modal, PageHeader } from '../components/ui'

export default function RequirementPage() {
  const { requirementId } = useParams()
  const navigate = useNavigate()

  const fetcher = useCallback(
    () =>
      Promise.all([reqApi.get(requirementId), reqApi.testCases(requirementId)]).then(
        ([requirement, cases]) => ({
          data: { requirement: requirement.data, testCases: cases.data },
        }),
      ),
    [requirementId],
  )

  const { data, error, loading, reload } = useResource(fetcher)
  const [form, setForm] = useState(null)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState(null)

  const createTestCase = (event) => {
    event.preventDefault()
    setBusy(true)
    setActionError(null)
    tcApi
      .create({ ...form, requirementId: Number(requirementId) })
      .then((response) => {
        setBusy(false)
        setForm(null)
        // Straight into the editor, since a test case without steps cannot run.
        navigate(`/test-cases/${response.data.id}`)
      })
      .catch((failure) => {
        setBusy(false)
        setActionError(describeError(failure))
      })
  }

  const duplicate = (id) => {
    setActionError(null)
    tcApi.duplicate(id).then(reload).catch((failure) => setActionError(describeError(failure)))
  }

  const remove = (testCase) => {
    if (!window.confirm(`Delete "${testCase.title}"? This also removes its run history.`)) return
    setActionError(null)
    tcApi.remove(testCase.id).then(reload).catch((failure) => setActionError(describeError(failure)))
  }

  if (loading && !data) return <Loading what="this requirement" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  const { requirement, testCases } = data

  return (
    <>
      <PageHeader
        eyebrow={requirement.epicTitle}
        title={`${requirement.code} · ${requirement.title}`}
        meta={
          <div className="meta-row">
            <RequirementStatusBadge status={requirement.derivedStatus} />
            {requirement.sprintName && (
              <span className="muted">In sprint: {requirement.sprintName}</span>
            )}
          </div>
        }
        actions={
          <button
            type="button"
            className="button"
            onClick={() => setForm({ title: '', description: '' })}
          >
            New test case
          </button>
        }
      />

      <ErrorBanner message={actionError} />

      <div className="split">
        <section className="card">
          <div className="card__head">
            <h2>Details</h2>
          </div>
          <div className="card__body stack">
            {requirement.description && (
              <div>
                <p className="label">Description</p>
                <p>{requirement.description}</p>
              </div>
            )}
            <div>
              <p className="label">Acceptance criteria</p>
              <p className={requirement.acceptanceCriteria ? 'pre' : 'muted'}>
                {requirement.acceptanceCriteria || 'None recorded.'}
              </p>
            </div>
          </div>
        </section>

        <section className="card">
          <div className="card__head">
            <h2>Linked test cases</h2>
            <span className="muted">{testCases.length}</span>
          </div>

          {testCases.length === 0 ? (
            <EmptyState
              title="No test cases yet"
              hint="A requirement stays waiting until every linked test passes."
            />
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Test case</th>
                  <th>Steps</th>
                  <th>Status</th>
                  <th aria-label="Actions" />
                </tr>
              </thead>
              <tbody>
                {testCases.map((testCase) => (
                  <tr key={testCase.id}>
                    <td>
                      <Link to={`/test-cases/${testCase.id}`} className="link-strong">
                        {testCase.title}
                      </Link>
                    </td>
                    <td>{testCase.steps.length}</td>
                    <td><TestCaseStatusBadge status={testCase.derivedStatus} /></td>
                    <td className="row-actions">
                      <button
                        type="button"
                        className="button button--ghost"
                        onClick={() => duplicate(testCase.id)}
                      >
                        Duplicate
                      </button>
                      <button
                        type="button"
                        className="button button--ghost button--danger"
                        onClick={() => remove(testCase)}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </div>

      {form && (
        <Modal
          title="New test case"
          onClose={() => setForm(null)}
          footer={
            <>
              <button type="button" className="button button--ghost" onClick={() => setForm(null)}>
                Cancel
              </button>
              <button type="submit" form="tc-form" className="button" disabled={busy}>
                {busy ? 'Creating…' : 'Create and add steps'}
              </button>
            </>
          }
        >
          <form id="tc-form" className="form" onSubmit={createTestCase}>
            <ErrorBanner message={actionError} />
            <Field label="Title">
              <input
                required
                maxLength={300}
                value={form.title}
                onChange={(event) => setForm({ ...form, title: event.target.value })}
              />
            </Field>
            <Field label="Description">
              <textarea
                rows={3}
                maxLength={2000}
                value={form.description}
                onChange={(event) => setForm({ ...form, description: event.target.value })}
              />
            </Field>
          </form>
        </Modal>
      )}
    </>
  )
}
