import axios from 'axios'

// Same-origin in production (Spring Boot serves the bundle); proxied by Vite
// to localhost:8080 in development. No hostnames baked into the source.
const client = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
})

export default client
