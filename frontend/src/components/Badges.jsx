// Status colours are fixed by the brief: verified green, failed red,
// waiting amber. Everything else reuses the same pill shape.

const REQUIREMENT_STATUS = {
  VERIFIED: { label: 'Verified', tone: 'verified' },
  FAILED: { label: 'Failed', tone: 'failed' },
  WAITING_FOR_TESTS: { label: 'Waiting for tests', tone: 'waiting' },
}

const TEST_CASE_STATUS = {
  PASSED: { label: 'Passed', tone: 'verified' },
  FAILED: { label: 'Failed', tone: 'failed' },
  IN_PROGRESS: { label: 'In progress', tone: 'waiting' },
  NOT_RUN: { label: 'Not run', tone: 'neutral' },
}

const PRIORITY = {
  CRITICAL: { label: 'Critical', tone: 'failed' },
  HIGH: { label: 'High', tone: 'waiting' },
  MEDIUM: { label: 'Medium', tone: 'info' },
  LOW: { label: 'Low', tone: 'neutral' },
}

const SPRINT_STATE = {
  PLANNED: { label: 'Planned', tone: 'neutral' },
  ACTIVE: { label: 'Active', tone: 'info' },
  COMPLETED: { label: 'Completed', tone: 'verified' },
}

function Pill({ entry, fallback }) {
  const resolved = entry ?? { label: fallback ?? 'Unknown', tone: 'neutral' }
  return <span className={`badge badge--${resolved.tone}`}>{resolved.label}</span>
}

export function RequirementStatusBadge({ status }) {
  return <Pill entry={REQUIREMENT_STATUS[status]} fallback={status} />
}

export function TestCaseStatusBadge({ status }) {
  return <Pill entry={TEST_CASE_STATUS[status]} fallback={status} />
}

export function PriorityBadge({ priority }) {
  return <Pill entry={PRIORITY[priority]} fallback={priority} />
}

export function SprintStateBadge({ state }) {
  return <Pill entry={SPRINT_STATE[state]} fallback={state} />
}
