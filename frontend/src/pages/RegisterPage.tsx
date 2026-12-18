import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate } from 'react-router-dom';
import { apiFetch, ApiError } from '../lib/api';
import { useAuthStore, UserProfile } from '../stores/authStore';
import { AppShell } from '../components/AppShell';

const INDUSTRIES = ['Aerospace', 'Automotive', 'Consumer Products', 'Energy', 'Industrial', 'Medical', 'Robotics', 'Other'];

const registerSchema = z.object({
  firstName: z.string().min(1, 'First Name is required'),
  lastName: z.string().min(1, 'Last Name is required'),
  email: z.string().email('Valid Email Address is required'),
  phone: z.string().min(7, 'Phone # is required'),
  mobile: z.string().optional(),
  company: z.string().min(1, 'Company is required'),
  industry: z.string().optional(),
  address: z.string().optional(),
  state: z.string().min(1, 'State is required'),
  password: z.string().min(8, 'Password must be at least 8 characters'),
});

type RegisterForm = z.infer<typeof registerSchema>;

interface CompanySuggestion {
  accountId: string;
  companyName: string;
  emailDomain: string | null;
}

export const RegisterPage: React.FC = () => {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const [suggestions, setSuggestions] = useState<CompanySuggestion[]>([]);
  const [selectedAccountId, setSelectedAccountId] = useState<string | null>(null);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    watch,
    setValue,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterForm>({ resolver: zodResolver(registerSchema) });

  const companyQuery = watch('company') || '';

  useEffect(() => {
    if (companyQuery.trim().length < 2 || selectedAccountId) {
      setSuggestions([]);
      return;
    }
    const timer = setTimeout(async () => {
      try {
        const res = await apiFetch<CompanySuggestion[]>(
          `/api/v1/auth/companies/suggest?q=${encodeURIComponent(companyQuery.trim())}`
        );
        setSuggestions(res);
      } catch {
        setSuggestions([]);
      }
    }, 200);
    return () => clearTimeout(timer);
  }, [companyQuery, selectedAccountId]);

  const onSubmit = async (values: RegisterForm) => {
    setServerError(null);
    try {
      const res = await apiFetch<{ accessToken: string; user: UserProfile }>('/api/v1/auth/register', {
        method: 'POST',
        body: JSON.stringify({ ...values, existingAccountId: selectedAccountId }),
      });
      setAuth(res.accessToken, res.user);
      navigate('/customer/home');
    } catch (err) {
      setServerError(err instanceof ApiError ? err.message : 'Registration failed.');
    }
  };

  const errorList = Object.values(errors).map((e) => e.message).filter(Boolean);

  return (
    <AppShell moduleName="MCLOUD Website" locationLabel="Register">
      <div className="max-w-2xl mx-auto bg-white border border-slate-200 rounded-xl shadow-sm p-6 mt-4">
        <h1 className="text-xl font-bold text-slate-900">Register for MCLOUD Customer PUP</h1>
        <p className="text-xs text-slate-500 mt-1">Fields marked * are required.</p>

        {(serverError || errorList.length > 0) && (
          <div className="mt-3 text-sm bg-red-50 border border-red-200 text-red-700 px-3 py-2 rounded">
            {serverError || errorList.join(' • ')}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-4 grid grid-cols-1 md:grid-cols-2 gap-4">
          <Input label="First Name *" {...register('firstName')} />
          <Input label="Last Name *" {...register('lastName')} />
          <Input label="Email Address *" type="email" {...register('email')} />
          <Input label="Phone # *" {...register('phone')} />
          <Input label="Mobile #" {...register('mobile')} />

          <div className="relative">
            <label className="block text-xs font-medium text-slate-700">Company *</label>
            <input
              {...register('company', {
                onChange: () => setSelectedAccountId(null),
              })}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
              autoComplete="off"
            />
            {suggestions.length > 0 && (
              <div className="absolute z-20 mt-1 w-full bg-white border border-slate-200 rounded-md shadow-lg max-h-48 overflow-y-auto">
                {suggestions.map((s) => (
                  <button
                    key={s.accountId}
                    type="button"
                    onClick={() => {
                      setValue('company', s.companyName);
                      setSelectedAccountId(s.accountId);
                      setSuggestions([]);
                    }}
                    className="w-full text-left px-3 py-2 text-xs hover:bg-blue-50"
                  >
                    {s.companyName} · {s.emailDomain || 'no-domain'}
                  </button>
                ))}
              </div>
            )}
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700">Industry</label>
            <select {...register('industry')} className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm bg-white">
              <option value="">Select industry...</option>
              {INDUSTRIES.map((ind) => (
                <option key={ind} value={ind}>{ind}</option>
              ))}
            </select>
          </div>

          <Input label="State *" {...register('state')} />
          <div className="md:col-span-2">
            <Input label="Address" {...register('address')} />
          </div>
          <div className="md:col-span-2">
            <Input label="Password * (min 8 chars)" type="password" {...register('password')} />
          </div>

          <div className="md:col-span-2">
            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full rounded-md bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white py-2.5 text-sm font-medium transition"
            >
              {isSubmitting ? 'Creating Account...' : 'Create Account & Continue'}
            </button>
          </div>
        </form>
      </div>
    </AppShell>
  );
};

const Input = React.forwardRef<HTMLInputElement, React.InputHTMLAttributes<HTMLInputElement> & { label: string }>(
  ({ label, ...props }, ref) => (
    <div>
      <label className="block text-xs font-medium text-slate-700">{label}</label>
      <input
        ref={ref}
        {...props}
        className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
    </div>
  )
);
Input.displayName = 'Input';
