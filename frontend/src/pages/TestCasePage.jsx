import { useCallback, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { describeError, execution, testCases as tcApi } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { TestCaseStatusBadge } from '../components/Badges'
import { EmptyState, ErrorBanner, Field, Loading, PageHeader } from '../components/ui'

const BLANK_STEP = { action: '', expectedResult: '' }

export default function TestCasePage() {
  const { testCaseId } = useParams()
  const navigate = useNavigate()

  const fetcher = useCallback(
    () =>
      Promise.all([tcApi.get(testCaseId), execution.history(testCaseId)]).then(
        ([testCase, history]) => ({ data: { testCase: testCase.data, history: history.data } }),
      ),
    [testCaseId],
  )

  const { data, error, loading, reload } = useResource(fetcher)
  const [draft, setDraft] = useState(null)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState(null)

  const beginEdit = (testCase) =>
    setDraft({
      title: testCase.title,
      description: testCase.description ?? '',
      steps: testCase.steps.map((step) => ({
        action: step.action,
        expectedResult: step.expectedResult,
      })),
    })

  const saveDraft = (event) => {
    event.preventDefault()
    setBusy(true)
    setActionError(null)
    const body = {
      title: draft.title,
      description: draft.description,
      steps: draft.steps.map((step, index) => ({ ...step, stepNumber: index + 1 })),
    }
    tcApi
      .update(testCaseId, body)
      .then(() => {
        setBusy(false)
        setDraft(null)
        reload()
      })
      .catch((failure) => {
        setBusy(false)
        setActionError(describeError(failure))
      })
  }

  const startRun = () => {
    setBusy(true)
    setActionError(null)
    execution
      .startRun(testCaseId, 'QA analyst')
      .then((response) => {
        setBusy(false)
        navigate(`/runs/${response.data.id}`)
      })
      .catch((failure) => {
        setBusy(false)
        setActionError(describeError(failure))
      })
  }

  if (loading && !data) return <Loading what="this test case" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  const { testCase, history } = data
  const steps = draft ? draft.steps : testCase.steps

  return (
    <>
      <PageHeader
        eyebrow={
          <Link to={`/requirements/${testCase.requirementId}`} className="muted">
            {testCase.requirementCode}
          </Link>
        }
        title={testCase.title}
        meta={<TestCaseStatusBadge status={testCase.derivedStatus} />}
        actions={
          draft ? null : (
            <>
              <button type="button" className="button button--ghost" onClick={() => beginEdit(testCase)}>
                Edit steps
              </button>
              <button
                type="button"
                className="button"
                onClick={startRun}
                disabled={busy || testCase.steps.length === 0}
                title={testCase.steps.length === 0 ? 'Add a step first' : undefined}
              >
                Run test
              </button>
            </>
          )
        }
      />

      <ErrorBanner message={actionError} />

      <div className="split">
        <section className="card">
          <div className="card__head">
            <h2>Steps</h2>
            {draft && (
              <button
                type="button"
                className="button button--ghost"
                onClick={() => setDraft({ ...draft, steps: [...draft.steps, { ...BLANK_STEP }] })}
              >
                Add step
              </button>
            )}
          </div>

          {!draft && steps.length === 0 && (
            <EmptyState
              title="No steps yet"
              hint="A test case needs at least one step before it can run."
              action={
                <button type="button" className="button" onClick={() => beginEdit(testCase)}>
                  Add steps
                </button>
              }
            />
          )}

          {!draft && steps.length > 0 && (
            <table className="table">
              <thead>
                <tr>
                  <th className="narrow">#</th>
                  <th>Action</th>
                  <th>Expected result</th>
                </tr>
              </thead>
              <tbody>
                {steps.map((step) => (
                  <tr key={step.id}>
                    <td className="narrow">{step.stepNumber}</td>
                    <td>{step.action}</td>
                    <td className="muted">{step.expectedResult}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}

          {draft && (
            <form id="steps-form" className="form pad" onSubmit={saveDraft}>
              <Field label="Title">
                <input
                  required
                  maxLength={300}
                  value={draft.title}
                  onChange={(event) => setDraft({ ...draft, title: event.target.value })}
                />
              </Field>
              <Field label="Description">
                <textarea
                  rows={2}
                  maxLength={2000}
                  value={draft.description}
                  onChange={(event) => setDraft({ ...draft, description: event.target.value })}
                />
              </Field>

              {draft.steps.map((step, index) => (
                <div className="step-edit" key={index}>
                  <div className="step-edit__head">
                    <span className="label">Step {index + 1}</span>
                    <button
                      type="button"
                      className="button button--ghost button--danger"
                      onClick={() =>
                        setDraft({
                          ...draft,
                          steps: draft.steps.filter((_, position) => position !== index),
                        })
                      }
                    >
                      Remove
                    </button>
                  </div>
                  <input
                    required
                    placeholder="Action"
                    maxLength={2000}
                    value={step.action}
                    onChange={(event) => {
                      const next = [...draft.steps]
                      next[index] = { ...step, action: event.target.value }
                      setDraft({ ...draft, steps: next })
                    }}
                  />
                  <input
                    required
                    placeholder="Expected result"
                    maxLength={2000}
                    value={step.expectedResult}
                    onChange={(event) => {
                      const next = [...draft.steps]
                      next[index] = { ...step, expectedResult: event.target.value }
                      setDraft({ ...draft, steps: next })
                    }}
                  />
                </div>
              ))}

              <div className="row-actions">
                <button type="button" className="button button--ghost" onClick={() => setDraft(null)}>
                  Cancel
                </button>
                <button type="submit" className="button" disabled={busy}>
                  {busy ? 'Saving…' : 'Save steps'}
                </button>
              </div>
            </form>
          )}
        </section>

        <section className="card">
          <div className="card__head">
            <h2>Run history</h2>
            <span className="muted">{history.length}</span>
          </div>
          {history.length === 0 ? (
            <EmptyState title="Never run" hint="Results will appear here once you run this test." />
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Started</th>
                  <th>By</th>
                  <th>Result</th>
                </tr>
              </thead>
              <tbody>
                {history.map((run) => (
                  <tr key={run.id}>
                    <td>
                      <Link to={`/runs/${run.id}`} className="link-strong">
                        {new Date(run.startedAt).toLocaleString()}
                      </Link>
                    </td>
                    <td className="muted">{run.executedBy ?? '—'}</td>
                    <td><TestCaseStatusBadge status={run.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </div>
    </>
  )
}
