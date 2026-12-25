import { useEffect, useState } from 'react'
import {
  Activity,
  CheckCircle2,
  Clock,
  Cpu,
  PlusCircle,
  RefreshCw,
  AlertTriangle,
  Terminal,
  X,
  Sparkles,
  Send,
} from 'lucide-react'

const API_BASE = 'http://localhost:8080/api/jobs'
const RAG_API = 'http://localhost:8000/ask'

const STATUS_STYLES = {
  COMPLETED: 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30',
  RUNNING: 'bg-blue-500/15 text-blue-400 border-blue-500/30',
  PENDING: 'bg-amber-500/15 text-amber-400 border-amber-500/30',
  FAILED: 'bg-red-500/15 text-red-400 border-red-500/30',
  DEAD_LETTER: 'bg-rose-500/20 text-rose-400 border-rose-500/40',
}

const PRIORITY_STYLES = {
  CRITICAL: 'text-rose-400 bg-rose-500/10 border-rose-500/30',
  HIGH: 'text-amber-400 bg-amber-500/10 border-amber-500/30',
  NORMAL: 'text-indigo-400 bg-indigo-500/10 border-indigo-500/30',
  LOW: 'text-slate-400 bg-slate-500/10 border-slate-500/30',
}

export default function App() {
  const [jobs, setJobs] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [selectedJob, setSelectedJob] = useState(null)

  const [form, setForm] = useState({
    name: '',
    taskType: 'REPORT',
    priority: 'HIGH',
    maxRetries: 2,
    simulateFailure: false,
  })

  // RAG Assistant state
  const [question, setQuestion] = useState('')
  const [ragLoading, setRagLoading] = useState(false)
  const [ragResult, setRagResult] = useState(null)
  const [ragError, setRagError] = useState('')

  const fetchJobs = async () => {
    try {
      const res = await fetch(API_BASE)
      if (!res.ok) throw new Error('Failed to fetch jobs')
      const data = await res.json()
      setJobs(data.sort((a, b) => b.id - a.id))
      setError('')
    } catch {
      setError('Cannot reach Spring Boot backend at http://localhost:8080')
    }
  }

  useEffect(() => {
    fetchJobs()
    const timer = setInterval(fetchJobs, 2000)
    return () => clearInterval(timer)
  }, [])

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.name.trim()) return
    setLoading(true)
    try {
      await fetch(API_BASE, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...form,
          maxRetries: Number(form.maxRetries),
        }),
      })
      setForm({ ...form, name: '' })
      await fetchJobs()
    } catch {
      setError('Failed to submit job')
    } finally {
      setLoading(false)
    }
  }

  const askRag = async (customQuestion, jobContext = null) => {
    const q = (customQuestion ?? question).trim()
    if (!q) return
    setRagLoading(true)
    setRagError('')
    try {
      const res = await fetch(RAG_API, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question: q, job_context: jobContext }),
      })
      if (!res.ok) throw new Error('RAG request failed')
      const data = await res.json()
      setRagResult(data)
    } catch {
      setRagError('Cannot reach RAG service at http://localhost:8000')
    } finally {
      setRagLoading(false)
    }
  }

  const handleAskSubmit = (e) => {
    e.preventDefault()
    askRag(question, null)
  }

  const stats = {
    total: jobs.length,
    running: jobs.filter((j) => j.status === 'RUNNING').length,
    pending: jobs.filter((j) => j.status === 'PENDING').length,
    completed: jobs.filter((j) => j.status === 'COMPLETED').length,
  }

  return (
    <div className="min-h-screen bg-[#0b0f19] text-slate-100 p-6">
      <div className="max-w-7xl mx-auto space-y-6">
        {/* Header */}
        <header className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-indigo-500/15 border border-indigo-500/30">
              <Cpu className="w-6 h-6 text-indigo-400" />
            </div>
            <div>
              <h1 className="text-2xl font-bold tracking-tight text-white">TaskFlow AI</h1>
              <p className="text-sm text-slate-400">
                Distributed Task Scheduling & Job Management Dashboard
              </p>
            </div>
          </div>
          <button
            onClick={fetchJobs}
            className="flex items-center gap-2 px-4 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-sm font-medium border border-slate-700 transition"
          >
            <RefreshCw className="w-4 h-4" />
            Refresh
          </button>
        </header>

        {error && (
          <div className="flex items-center gap-2 p-3 rounded-lg bg-rose-500/10 border border-rose-500/30 text-rose-300 text-sm">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            {error}
          </div>
        )}

        {/* Stats Row */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <StatCard label="Total Jobs" value={stats.total} icon={Activity} color="text-indigo-400" />
          <StatCard label="Running" value={stats.running} icon={Cpu} color="text-blue-400" />
          <StatCard label="Pending" value={stats.pending} icon={Clock} color="text-amber-400" />
          <StatCard label="Completed" value={stats.completed} icon={CheckCircle2} color="text-emerald-400" />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Submit Job Form */}
          <form
            onSubmit={handleSubmit}
            className="bg-[#111827] border border-slate-800 rounded-xl p-5 space-y-4 h-fit"
          >
            <h2 className="text-lg font-semibold flex items-center gap-2">
              <PlusCircle className="w-5 h-5 text-indigo-400" />
              Submit New Job
            </h2>

            <div>
              <label className="block text-xs text-slate-400 mb-1">Job Name</label>
              <input
                type="text"
                required
                placeholder="e.g. Monthly-Report-Gen"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs text-slate-400 mb-1">Task Type</label>
                <select
                  value={form.taskType}
                  onChange={(e) => setForm({ ...form, taskType: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-indigo-500"
                >
                  <option value="REPORT">REPORT</option>
                  <option value="DATA_SYNC">DATA_SYNC</option>
                  <option value="NOTIFY">NOTIFY</option>
                  <option value="SECURITY">SECURITY</option>
                  <option value="MAINTENANCE">MAINTENANCE</option>
                </select>
              </div>

              <div>
                <label className="block text-xs text-slate-400 mb-1">Priority</label>
                <select
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-indigo-500"
                >
                  <option value="CRITICAL">CRITICAL</option>
                  <option value="HIGH">HIGH</option>
                  <option value="NORMAL">NORMAL</option>
                  <option value="LOW">LOW</option>
                </select>
              </div>
            </div>

            <div>
              <label className="block text-xs text-slate-400 mb-1">Max Retries</label>
              <input
                type="number"
                min="0"
                max="5"
                value={form.maxRetries}
                onChange={(e) => setForm({ ...form, maxRetries: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Max Retries</label>
              <input
                type="number"
                min="0"
                max="5"
                value={form.maxRetries}
                onChange={(e) => setForm({ ...form, maxRetries: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>

            {/* Paste the checkbox block right here */}
            <label className="flex items-center gap-2 text-xs text-slate-300 cursor-pointer">
              <input
                type="checkbox"
                checked={form.simulateFailure}
                onChange={(e) => setForm({ ...form, simulateFailure: e.target.checked })}
                className="rounded border-slate-600 bg-slate-900 accent-rose-500"
              />
              Simulate failure (test exponential backoff → DEAD_LETTER)
            </label>

            <button
              type="submit"
              disabled={loading}
              className="w-full py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 font-medium text-sm transition"
            >
              {loading ? 'Submitting...' : 'Enqueue Job'}
            </button>
            <button
              type="submit"
              disabled={loading}
              className="w-full py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 font-medium text-sm transition"
            >
              {loading ? 'Submitting...' : 'Enqueue Job'}
            </button>
          </form>

          {/* Job Queue Table */}
          <div className="lg:col-span-2 bg-[#111827] border border-slate-800 rounded-xl overflow-hidden">
            <div className="px-5 py-4 border-b border-slate-800 flex items-center justify-between">
              <h2 className="text-lg font-semibold">Live Job Queue</h2>
              <span className="text-xs text-slate-400">Auto-refreshing every 2s</span>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-sm text-left">
                <thead className="bg-slate-900/60 text-slate-400 text-xs uppercase">
                  <tr>
                    <th className="px-4 py-3">ID</th>
                    <th className="px-4 py-3">Name</th>
                    <th className="px-4 py-3">Priority</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Worker</th>
                    <th className="px-4 py-3 text-right">Logs</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/80">
                  {jobs.length === 0 ? (
                    <tr>
                      <td colSpan="6" className="px-4 py-8 text-center text-slate-500">
                        No jobs yet. Submit one on the left to watch workers pick it up.
                      </td>
                    </tr>
                  ) : (
                    jobs.map((job) => (
                      <tr key={job.id} className="hover:bg-slate-800/40 transition">
                        <td className="px-4 py-3 font-mono text-slate-400">#{job.id}</td>
                        <td className="px-4 py-3">
                          <div className="font-medium text-white">{job.name}</div>
                          <div className="text-xs text-slate-500">{job.taskType}</div>
                        </td>
                        <td className="px-4 py-3">
                          <span
                            className={`px-2 py-0.5 rounded-full text-xs font-medium border ${
                              PRIORITY_STYLES[job.priority] || PRIORITY_STYLES.NORMAL
                            }`}
                          >
                            {job.priority}
                          </span>
                        </td>
                        <td className="px-4 py-3">
                          <span
                            className={`px-2.5 py-0.5 rounded-full text-xs font-medium border ${
                              STATUS_STYLES[job.status] || STATUS_STYLES.PENDING
                            }`}
                          >
                            {job.status}
                          </span>
                        </td>
                        <td className="px-4 py-3 font-mono text-xs text-slate-300">
                          {job.assignedWorker || '—'}
                        </td>
                        <td className="px-4 py-3 text-right">
                          <button
                            onClick={() => setSelectedJob(job)}
                            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-md bg-slate-800 hover:bg-slate-700 text-xs text-indigo-300 border border-slate-700"
                          >
                            <Terminal className="w-3.5 h-3.5" />
                            Inspect
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        {/* RAG Assistant Panel */}
        <section className="bg-[#111827] border border-slate-800 rounded-xl p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-lg font-semibold flex items-center gap-2">
              <Sparkles className="w-5 h-5 text-purple-400" />
              TaskFlow RAG Assistant
            </h2>
            <span className="text-xs text-slate-400">
              Powered by FastAPI + ChromaDB (port 8000)
            </span>
          </div>

          <form onSubmit={handleAskSubmit} className="flex gap-3">
            <input
              type="text"
              placeholder="Ask about scheduling, exponential backoff, DEAD_LETTER, or troubleshooting..."
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              className="flex-1 px-3 py-2.5 rounded-lg bg-slate-900 border border-slate-700 text-sm focus:outline-none focus:border-purple-500"
            />
            <button
              type="submit"
              disabled={ragLoading}
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-lg bg-purple-600 hover:bg-purple-500 disabled:opacity-50 font-medium text-sm transition"
            >
              <Send className="w-4 h-4" />
              {ragLoading ? 'Thinking...' : 'Ask'}
            </button>
          </form>

          {ragError && (
            <div className="text-xs text-rose-400">{ragError}</div>
          )}

          {ragResult && (
            <div className="bg-slate-950 border border-slate-800 rounded-lg p-4 space-y-3">
              <div className="text-sm text-slate-200 whitespace-pre-wrap leading-relaxed">
                {ragResult.answer}
              </div>
              {ragResult.sources?.length > 0 && (
                <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-slate-800">
                  <span className="text-xs text-slate-500">Sources:</span>
                  {ragResult.sources.map((src, i) => (
                    <span
                      key={i}
                      className="px-2 py-0.5 rounded-full text-xs bg-purple-500/15 text-purple-300 border border-purple-500/30"
                    >
                      {src}
                    </span>
                  ))}
                </div>
              )}
            </div>
          )}
        </section>

        {/* Decision Log Modal */}
        {selectedJob && (
          <div className="fixed inset-0 bg-black/70 flex items-center justify-center p-4 z-50">
            <div className="bg-[#111827] border border-slate-700 rounded-xl max-w-2xl w-full p-5 space-y-4">
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <div>
                  <h3 className="text-lg font-semibold text-white">
                    Decision Log — {selectedJob.name} (#{selectedJob.id})
                  </h3>
                  <p className="text-xs text-slate-400">
                    Worker: {selectedJob.assignedWorker || 'unassigned'} · Status: {selectedJob.status}
                  </p>
                </div>
                <button
                  onClick={() => setSelectedJob(null)}
                  className="p-1 rounded-lg hover:bg-slate-800 text-slate-400"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
              <pre className="bg-slate-950 border border-slate-800 rounded-lg p-4 text-xs font-mono text-emerald-300 whitespace-pre-wrap overflow-x-auto max-h-72">
                {selectedJob.decisionLog || 'No log entries recorded yet.'}
              </pre>
              <div className="flex justify-end">
                <button
                  onClick={() => {
                    const ctx = `Job #${selectedJob.id} (${selectedJob.name}, status=${selectedJob.status}, worker=${selectedJob.assignedWorker}):\n${selectedJob.decisionLog}`
                    setQuestion(`Explain why job ${selectedJob.name} behaved this way`)
                    askRag(`Explain the scheduling and execution decision log for ${selectedJob.name}`, ctx)
                    setSelectedJob(null)
                  }}
                  className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-purple-600 hover:bg-purple-500 text-xs font-medium transition"
                >
                  <Sparkles className="w-3.5 h-3.5" />
                  Explain with AI
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}

function StatCard({ label, value, icon: Icon, color }) {
  return (
    <div className="bg-[#111827] border border-slate-800 rounded-xl p-4 flex items-center justify-between">
      <div>
        <p className="text-xs text-slate-400 uppercase tracking-wider">{label}</p>
        <p className="text-2xl font-bold mt-1 text-white">{value}</p>
      </div>
      <Icon className={`w-6 h-6 ${color}`} />
    </div>
  )
}