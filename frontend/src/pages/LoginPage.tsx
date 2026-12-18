import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate } from 'react-router-dom';
import { apiFetch, ApiError } from '../lib/api';
import { useAuthStore, UserProfile } from '../stores/authStore';
import { AppShell } from '../components/AppShell';

const loginSchema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type LoginForm = z.infer<typeof loginSchema>;

export const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const { setAuth, rememberedProcess } = useAuthStore();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({ resolver: zodResolver(loginSchema) });

  const onSubmit = async (values: LoginForm) => {
    setServerError(null);
    try {
      const res = await apiFetch<{ accessToken: string; user: UserProfile }>('/api/v1/auth/login', {
        method: 'POST',
        body: JSON.stringify(values),
      });
      setAuth(res.accessToken, res.user);
      if (res.user.role === 'SALES_ENGINEER') navigate('/sales/quote-builder');
      else if (res.user.role === 'PROJECT_MANAGER') navigate('/pm/project-management');
      else if (res.user.role === 'CRM_USER') navigate('/crm');
      else navigate('/customer/home');
    } catch (err) {
      setServerError(err instanceof ApiError ? err.message : 'Unable to sign in.');
    }
  };

  return (
    <AppShell moduleName="MCLOUD Website" locationLabel="Sign In">
      <div className="max-w-md mx-auto bg-white border border-slate-200 rounded-xl shadow-sm p-6 mt-8">
        <h1 className="text-xl font-bold text-slate-900">Sign In to MCLOUD OS</h1>
        {rememberedProcess && (
          <div className="mt-2 text-xs bg-blue-50 border border-blue-200 text-blue-800 px-3 py-2 rounded">
            Selected process: <strong>{rememberedProcess}</strong>. Sign in to continue to Portal Home.
          </div>
        )}
        {serverError && (
          <div className="mt-3 text-sm bg-red-50 border border-red-200 text-red-700 px-3 py-2 rounded">
            {serverError}
          </div>
        )}
        <form onSubmit={handleSubmit(onSubmit)} className="mt-4 space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-700">Email Address</label>
            <input
              type="email"
              {...register('email')}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            {errors.email && <p className="text-xs text-red-600 mt-1">{errors.email.message}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">Password</label>
            <input
              type="password"
              {...register('password')}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            {errors.password && <p className="text-xs text-red-600 mt-1">{errors.password.message}</p>}
          </div>
          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full rounded-md bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white py-2 text-sm font-medium transition"
          >
            {isSubmitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <p className="mt-4 text-xs text-slate-600 text-center">
          New to MCLOUD?{' '}
          <Link to="/register" className="text-blue-600 hover:underline font-medium">
            Register Now
          </Link>
        </p>
      </div>
    </AppShell>
  );
};
