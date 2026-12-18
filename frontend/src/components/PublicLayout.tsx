import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuthStore } from '../stores/authStore';
import { apiFetch, ApiError } from '../lib/api';
import { Layers } from 'lucide-react';

const NEWSLETTER_PROCESSES = [
  'Injection Molding',
  'Die Casting',
  'Thermoforming',
  'Compression Molding',
  'Extrusions',
];

export const PublicLayout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout, setRememberedProcess } = useAuthStore();
  const navigate = useNavigate();
  const location = useLocation();

  const [newsletterEmail, setNewsletterEmail] = useState('');
  const [selectedProcesses, setSelectedProcesses] = useState<string[]>([]);
  const [newsletterMsg, setNewsletterMsg] = useState<string | null>(null);
  const [newsletterErr, setNewsletterErr] = useState<string | null>(null);

  const handleGetQuote = (process?: string) => {
    setRememberedProcess(process || 'Injection Molding');
    if (user) {
      navigate('/customer/home');
    } else {
      navigate('/login');
    }
  };

  const handleNewsletter = async (e: React.FormEvent) => {
    e.preventDefault();
    setNewsletterMsg(null);
    setNewsletterErr(null);
    try {
      await apiFetch('/api/v1/public/newsletter', {
        method: 'POST',
        body: JSON.stringify({ email: newsletterEmail, processes: selectedProcesses }),
      });
      setNewsletterMsg('Subscribed to MCLOUD engineering updates.');
      setNewsletterEmail('');
    } catch (err) {
      setNewsletterErr(err instanceof ApiError ? err.message : 'Subscription failed.');
    }
  };

  const toggleProcess = (proc: string) => {
    setSelectedProcesses((prev) =>
      prev.includes(proc) ? prev.filter((p) => p !== proc) : [...prev, proc]
    );
  };

  const navItems = [
    { to: '/', label: 'Home' },
    { to: '/services', label: 'Services' },
    { to: '/industries', label: 'Industries' },
    { to: '/resources', label: 'Resource Center' },
    { to: '/contact', label: 'Contact / Quote' },
    { to: '/org-chart', label: 'Org Chart' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-white text-slate-900">
      {/* Top Navigation Bar (FR-WEB-01, FR-WEB-02) */}
      <header className="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2 font-bold text-slate-900">
            <Layers className="h-6 w-6 text-blue-600" />
            <span>MCLOUD</span>
            <span className="text-xs font-medium px-2 py-0.5 rounded bg-blue-50 text-blue-700">
              by PrintForm
            </span>
          </Link>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium">
            {navItems.map((item) => (
              <Link
                key={item.to}
                to={item.to}
                className={
                  location.pathname === item.to
                    ? 'text-blue-600 font-semibold'
                    : 'text-slate-600 hover:text-slate-900'
                }
              >
                {item.label}
              </Link>
            ))}
          </nav>

          <div className="flex items-center gap-2.5 text-sm">
            {user ? (
              <>
                <span className="hidden sm:inline text-xs text-slate-600">
                  Signed in as <strong>{user.fullName}</strong>
                </span>
                <button
                  onClick={() => {
                    logout();
                    navigate('/');
                  }}
                  className="px-3 py-1.5 rounded-md border border-slate-300 text-slate-700 hover:bg-slate-50 text-xs font-medium"
                >
                  Sign Out
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-3 py-1.5 rounded-md text-slate-700 hover:bg-slate-100 font-medium"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  className="px-3 py-1.5 rounded-md border border-slate-300 text-slate-700 hover:bg-slate-50 font-medium"
                >
                  Register Now
                </Link>
              </>
            )}
            <button
              onClick={() => handleGetQuote()}
              className="px-4 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white font-medium shadow-sm transition"
            >
              Get Quote Now
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1">{children}</main>

      {/* Footer (FR-WEB-09) */}
      <footer className="bg-slate-900 text-slate-300 border-t border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12 grid grid-cols-1 md:grid-cols-5 gap-8 text-xs">
          <div>
            <div className="text-white font-bold text-sm mb-2">MCLOUD · PrintForm, LLC</div>
            <p className="text-slate-400">3423 Piedmont Rd NE, Atlanta, GA 30305</p>
            <p className="text-slate-400 mt-1">(404) 999-4916 · ITAR Registered</p>
          </div>

          <div>
            <div className="text-white font-semibold mb-2">Applications</div>
            <ul className="space-y-1.5 text-slate-400">
              <li>Tooling & Production Molds</li>
              <li>Family & Multi-Cavity</li>
              <li>Insert & Overmolding</li>
              <li>High-Volume Reorders</li>
            </ul>
          </div>

          <div>
            <div className="text-white font-semibold mb-2">Industries</div>
            <ul className="space-y-1.5 text-slate-400">
              <li><Link to="/industries" className="hover:text-white">Medical & Life Sciences</Link></li>
              <li><Link to="/industries" className="hover:text-white">Industrial & Robotics</Link></li>
              <li><Link to="/industries" className="hover:text-white">Mobility & Energy</Link></li>
              <li><Link to="/industries" className="hover:text-white">Consumer Products</Link></li>
            </ul>
          </div>

          <div>
            <div className="text-white font-semibold mb-2">Services</div>
            <ul className="space-y-1.5 text-slate-400">
              <li><Link to="/services" className="hover:text-white">Injection Molding</Link></li>
              <li><Link to="/services" className="hover:text-white">Forming & Thermoforming</Link></li>
              <li><Link to="/services" className="hover:text-white">Die Cast Tooling</Link></li>
              <li><Link to="/services" className="hover:text-white">Extrusions</Link></li>
            </ul>
          </div>

          <div>
            <div className="text-white font-semibold mb-2">Newsletter</div>
            <form onSubmit={handleNewsletter} className="space-y-2">
              <input
                type="email"
                required
                placeholder="Work email"
                value={newsletterEmail}
                onChange={(e) => setNewsletterEmail(e.target.value)}
                className="w-full rounded bg-slate-800 border border-slate-700 px-2.5 py-1.5 text-white text-xs"
              />
              <div className="flex flex-wrap gap-2">
                {NEWSLETTER_PROCESSES.map((p) => (
                  <label key={p} className="flex items-center gap-1 text-[11px] text-slate-400 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={selectedProcesses.includes(p)}
                      onChange={() => toggleProcess(p)}
                    />
                    {p}
                  </label>
                ))}
              </div>
              <button
                type="submit"
                className="w-full rounded bg-blue-600 hover:bg-blue-500 text-white py-1.5 font-medium"
              >
                Subscribe
              </button>
              {newsletterMsg && <p className="text-emerald-400">{newsletterMsg}</p>}
              {newsletterErr && <p className="text-red-400">{newsletterErr}</p>}
            </form>
          </div>
        </div>
      </footer>
    </div>
  );
};
