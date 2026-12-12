import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
  describeError,
  execution,
  requirements as reqApi,
  testCases as tcApi,
} from '../api/endpoints'
import { useResource } from '../api/useResource'
import { RequirementStatusBadge, TestCaseStatusBadge } from '../components/Badges'
import { ErrorBanner, Loading, PageHeader } from '../components/ui'

export default function RunPage() {
  const { runId } = useParams()

  // Chained because a run only names its test case, and the requirement is a
  // further hop up. Loading all three lets the page show the knock-on effect
  // of a result without a second visit.
  const fetcher = useCallback(
    () =>
      execution.getRun(runId).then((run) =>
        tcApi.get(run.data.testCaseId).then((testCase) =>
          reqApi.get(testCase.data.requirementId).then((requirement) => ({
            data: {
              run: run.data,
              testCase: testCase.data,
              requirement: requirement.data,
            },
          })),
        ),
      ),
    [runId],
  )

  const { data, error, loading, reload } = useResource(fetcher)
  const [busyStep, setBusyStep] = useState(null)
  const [actionError, setActionError] = useState(null)

  const record = (stepId, outcome) => {
    setBusyStep(stepId)
    setActionError(null)
    execution
      .recordResult(runId, { stepId, outcome, comment: null })
      .then(() => {
        setBusyStep(null)
        reload()
      })
      .catch((failure) => {
        setBusyStep(null)
        setActionError(describeError(failure))
      })
  }

  if (loading && !data) return <Loading what="this run" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  const { run, testCase, requirement } = data
  const resultByStep = new Map(run.stepResults.map((result) => [result.stepId, result]))

  return (
    <>
      <PageHeader
        eyebrow={
          <Link to={`/test-cases/${testCase.id}`} className="muted">
            {testCase.title}
          </Link>
        }
        title="Test run"
        meta={
          <div className="meta-row">
            <TestCaseStatusBadge status={run.status} />
            <span className="muted">
              Started {new Date(run.startedAt).toLocaleString()}
              {run.executedBy ? ` by ${run.executedBy}` : ''}
            </span>
          </div>
        }
      />

      <ErrorBanner message={actionError} />

      <div className="banner banner--info">
        <span>
          Requirement <code>{requirement.code}</code> — {requirement.title}
        </span>
        <RequirementStatusBadge status={requirement.derivedStatus} />
      </div>

      <section className="card">
        <div className="card__head">
          <h2>Steps</h2>
          <span className="muted">
            {run.stepResults.length} of {testCase.steps.length} recorded
          </span>
        </div>
        <table className="table">
          <thead>
            <tr>
              <th className="narrow">#</th>
              <th>Action</th>
              <th>Expected result</th>
              <th>Result</th>
            </tr>
          </thead>
          <tbody>
            {testCase.steps.map((step) => {
              const result = resultByStep.get(step.id)
              return (
                <tr key={step.id}>
                  <td className="narrow">{step.stepNumber}</td>
                  <td>{step.action}</td>
                  <td className="muted">{step.expectedResult}</td>
                  <td>
                    <div className="result-buttons">
                      <button
                        type="button"
                        className={`chip chip--pass ${result?.outcome === 'PASS' ? 'is-on' : ''}`}
                        onClick={() => record(step.id, 'PASS')}
                        disabled={busyStep === step.id}
                      >
                        Pass
                      </button>
                      <button
                        type="button"
                        className={`chip chip--fail ${result?.outcome === 'FAIL' ? 'is-on' : ''}`}
                        onClick={() => record(step.id, 'FAIL')}
                        disabled={busyStep === step.id}
                      >
                        Fail
                      </button>
                    </div>
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </section>
    </>
  )
}
