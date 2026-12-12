import client from './client'

// Every backend call in one place, so a route change touches one file.

export const projects = {
  list: (includeArchived = false) =>
    client.get('/projects', { params: { includeArchived } }),
  get: (id) => client.get(`/projects/${id}`),
  create: (body) => client.post('/projects', body),
  update: (id, body) => client.put(`/projects/${id}`, body),
  setArchived: (id, value) =>
    client.put(`/projects/${id}/archived`, null, { params: { value } }),
  requirements: (id) => client.get(`/projects/${id}/requirements`),
}

export const epics = {
  listByProject: (projectId, includeArchived = false) =>
    client.get(`/projects/${projectId}/epics`, { params: { includeArchived } }),
  create: (body) => client.post('/epics', body),
  update: (id, body) => client.put(`/epics/${id}`, body),
  setArchived: (id, value) =>
    client.put(`/epics/${id}/archived`, null, { params: { value } }),
}

export const requirements = {
  listByEpic: (epicId, status) =>
    client.get(`/epics/${epicId}/requirements`, { params: status ? { status } : {} }),
  get: (id) => client.get(`/requirements/${id}`),
  create: (body) => client.post('/requirements', body),
  update: (id, body) => client.put(`/requirements/${id}`, body),
  setArchived: (id, value) =>
    client.put(`/requirements/${id}/archived`, null, { params: { value } }),
  testCases: (id) => client.get(`/requirements/${id}/test-cases`),
}

export const testCases = {
  get: (id) => client.get(`/test-cases/${id}`),
  create: (body) => client.post('/test-cases', body),
  update: (id, body) => client.put(`/test-cases/${id}`, body),
  duplicate: (id) => client.post(`/test-cases/${id}/duplicate`),
  remove: (id) => client.delete(`/test-cases/${id}`),
}

export const sprints = {
  listByProject: (projectId) => client.get(`/projects/${projectId}/sprints`),
  get: (id) => client.get(`/sprints/${id}`),
  create: (body) => client.post('/sprints', body),
  update: (id, body) => client.put(`/sprints/${id}`, body),
  setState: (id, state) => client.put(`/sprints/${id}/state`, { state }),
  addRequirement: (id, requirementId) =>
    client.post(`/sprints/${id}/requirements/${requirementId}`),
  removeRequirement: (id, requirementId) =>
    client.delete(`/sprints/${id}/requirements/${requirementId}`),
  board: (id) => client.get(`/sprints/${id}/board`),
}

export const execution = {
  startRun: (testCaseId, executedBy) =>
    client.post(`/test-cases/${testCaseId}/runs`, { executedBy }),
  history: (testCaseId) => client.get(`/test-cases/${testCaseId}/runs`),
  getRun: (runId) => client.get(`/runs/${runId}`),
  recordResult: (runId, body) => client.post(`/runs/${runId}/results`, body),
}

/** Turns an axios failure into a sentence worth showing a user. */
export function describeError(error) {
  if (error?.response?.data?.message) return error.response.data.message
  if (error?.response) return `Request failed (HTTP ${error.response.status})`
  return 'Could not reach the server. Is the backend running?'
}
