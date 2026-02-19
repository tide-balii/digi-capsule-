"use client";

import { useState } from 'react';
import Link from 'next/link';
import { register } from '@/lib/api';
import Card from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import ErrorBanner from '@/components/ui/ErrorBanner';

export default function RegisterPage() {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const [success, setSuccess] = useState(false);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            await register(username, password);
            setSuccess(true);
            setTimeout(() => {
                window.location.href = '/dashboard';
            }, 1000);
        } catch (err: unknown) {
            setError(err instanceof Error ? err.message : 'Registration failed');
        } finally {
            setLoading(false);
        }
    };

    if (success) {
        return (
            <div className="flex items-center justify-center min-h-[70vh]">
                <Card padding="lg" className="max-w-md w-full text-center animate-fade-in-up">
                    <div className="w-14 h-14 rounded-xl bg-success-surface border border-success/20 flex items-center justify-center mx-auto mb-4">
                        <svg className="w-7 h-7 text-success" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                            <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" />
                        </svg>
                    </div>
                    <h1 className="text-2xl font-bold text-text mb-2">Registration Successful</h1>
                    <p className="text-text-muted">Redirecting to dashboard...</p>
                </Card>
            </div>
        );
    }

    return (
        <div className="flex items-center justify-center min-h-[70vh]">
            <div className="w-full max-w-md animate-fade-in-up">
                <div className="text-center mb-8">
                    <div className="w-14 h-14 rounded-xl bg-primary/10 border border-primary/20 flex items-center justify-center mx-auto mb-4">
                        <svg className="w-7 h-7 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
                            <path strokeLinecap="round" strokeLinejoin="round" d="M19 7.5v3m0 0v3m0-3h3m-3 0h-3m-2.25-4.125a3.375 3.375 0 11-6.75 0 3.375 3.375 0 016.75 0zM4 19.235v-.11a6.375 6.375 0 0112.75 0v.109A12.318 12.318 0 0110.374 21c-2.331 0-4.512-.645-6.374-1.766z" />
                        </svg>
                    </div>
                    <h1 className="text-2xl font-bold text-text">Create your account</h1>
                    <p className="text-text-muted mt-1">Start preserving memories today</p>
                </div>

                <Card padding="lg">
                    {error && (
                        <div className="mb-5">
                            <ErrorBanner message={error} />
                        </div>
                    )}
                    <form onSubmit={handleSubmit} className="space-y-5">
                        <Input
                            label="Email"
                            type="email"
                            id="register-email"
                            value={username}
                            onChange={(e) => setUsername(e.target.value)}
                            required
                            minLength={3}
                            placeholder="you@example.com"
                            autoComplete="email"
                        />
                        <Input
                            label="Password"
                            type="password"
                            id="register-password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            required
                            minLength={6}
                            placeholder="At least 6 characters"
                            autoComplete="new-password"
                            hint="Must be at least 6 characters"
                        />
                        <Button
                            type="submit"
                            variant="primary"
                            size="lg"
                            isLoading={loading}
                            className="w-full"
                        >
                            {loading ? 'Creating account...' : 'Create account'}
                        </Button>
                    </form>
                    <p className="mt-6 text-center text-sm text-text-muted">
                        Already have an account?{" "}
                        <Link href="/login" className="text-primary font-medium hover:underline">
                            Sign in
                        </Link>
                    </p>
                </Card>
            </div>
        </div>
    );
}
