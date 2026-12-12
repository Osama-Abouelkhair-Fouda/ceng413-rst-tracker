import { useCallback } from 'react'
import { Link, useParams } from 'react-router-dom'
import { sprints as sprintApi } from '../api/endpoints'
import { useResource } from '../api/useResource'
import { PriorityBadge, RequirementStatusBadge, SprintStateBadge } from '../components/Badges'
import { EmptyState, ErrorBanner, Loading, PageHeader } from '../components/ui'

export default function BoardPage() {
  const { sprintId } = useParams()
  const fetcher = useCallback(() => sprintApi.board(sprintId), [sprintId])
  const { data, error, loading, reload } = useResource(fetcher)

  if (loading && !data) return <Loading what="the board" />
  if (error && !data) return <ErrorBanner message={error} onRetry={reload} />
  if (!data) return null

  return (
    <>
      <PageHeader
        eyebrow="Sprint board"
        title={data.sprintName}
        meta={<SprintStateBadge state={data.state} />}
        actions={
          <button type="button" className="button button--ghost" onClick={reload}>
            Refresh
          </button>
        }
      />

      <div className="tiles">
        <div className="tile tile--verified">
          <span className="tile__value">{data.verifiedCount}</span>
          <span className="tile__label">Verified</span>
        </div>
        <div className="tile tile--failed">
          <span className="tile__value">{data.failedCount}</span>
          <span className="tile__label">Failed</span>
        </div>
        <div className="tile tile--waiting">
          <span className="tile__value">{data.waitingCount}</span>
          <span className="tile__label">Waiting for tests</span>
        </div>
      </div>

      {data.rows.length === 0 ? (
        <EmptyState
          title="This sprint is empty"
          hint="Add requirements to the sprint to see them here."
        />
      ) : (
        <div className="card">
          <table className="table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Requirement</th>
                <th>Epic</th>
                <th>Status</th>
                <th className="narrow">Passed</th>
                <th className="narrow">Failed</th>
                <th className="narrow">Not run</th>
              </tr>
            </thead>
            <tbody>
              {data.rows.map((row) => (
                <tr key={row.requirementId}>
                  <td><code>{row.code}</code></td>
                  <td>
                    <Link to={`/requirements/${row.requirementId}`} className="link-strong">
                      {row.title}
                    </Link>
                  </td>
                  <td>
                    <span className="muted">{row.epicTitle}</span>{' '}
                    <PriorityBadge priority={row.epicPriority} />
                  </td>
                  <td><RequirementStatusBadge status={row.derivedStatus} /></td>
                  <td className="narrow">{row.passedCount}</td>
                  <td className="narrow">{row.failedCount}</td>
                  <td className="narrow">{row.notRunCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
