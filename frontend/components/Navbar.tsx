"use client";

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState, useCallback } from 'react';
import { logout, getSession } from '../lib/api';
import { useTheme } from './ThemeProvider';

export default function Navbar() {
    const router = useRouter();
    const [isLoggedIn, setIsLoggedIn] = useState(false);
    const [mobileOpen, setMobileOpen] = useState(false);
    const { theme, toggleTheme } = useTheme();

    const checkAuth = useCallback(async () => {
        try {
            const session = await getSession();
            setIsLoggedIn(session.ok);
        } catch {
            setIsLoggedIn(false);
        }
    }, []);

    useEffect(() => {
        // eslint-disable-next-line react-hooks/set-state-in-effect -- legitimate: setting state after async data fetch
        checkAuth();
    }, [checkAuth]);

    const handleLogout = async () => {
        try {
            await logout();
            setIsLoggedIn(false);
            router.push('/login');
            router.refresh();
        } catch (err) {
            console.error("Logout failed", err);
        }
    };

    const navLinks = isLoggedIn ? (
        <>
            <Link href="/dashboard" className="text-sm font-medium text-text-muted hover:text-text transition-colors">
                Dashboard
            </Link>
            <Link href="/capsules/create" className="text-sm font-medium text-text-muted hover:text-text transition-colors">
                Create
            </Link>
            <button
                onClick={handleLogout}
                className="text-sm font-medium text-danger hover:opacity-80 transition-colors cursor-pointer"
            >
                Logout
            </button>
        </>
    ) : (
        <>
            <Link href="/login" className="text-sm font-medium text-text-muted hover:text-text transition-colors">
                Login
            </Link>
            <Link href="/register" className="text-sm font-medium text-text-muted hover:text-text transition-colors">
                Register
            </Link>
        </>
    );

    return (
        <nav className="sticky top-0 z-50 border-b border-border bg-surface/80 backdrop-blur-lg">
            <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
                <div className="flex items-center justify-between h-16">
                    {/* Logo */}
                    <Link href="/" className="flex items-center gap-2 group">
                        <div className="w-8 h-8 rounded-lg bg-primary flex items-center justify-center text-primary-foreground font-bold text-sm group-hover:shadow-md transition-shadow">
                            DC
                        </div>
                        <span className="text-lg font-bold text-text tracking-tight">
                            Digi Capsule
                        </span>
                    </Link>

                    {/* Desktop nav */}
                    <div className="hidden sm:flex items-center gap-6">
                        {navLinks}
                        {/* Theme toggle */}
                        <button
                            onClick={toggleTheme}
                            className="p-2 rounded-[var(--radius)] hover:bg-surface-inset transition-colors cursor-pointer"
                            aria-label={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
                        >
                            {theme === "light" ? (
                                <svg className="w-4 h-4 text-text-muted" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
                                </svg>
                            ) : (
                                <svg className="w-4 h-4 text-text-muted" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
                                </svg>
                            )}
                        </button>
                    </div>

                    {/* Mobile menu button */}
                    <div className="flex items-center gap-2 sm:hidden">
                        <button
                            onClick={toggleTheme}
                            className="p-2 rounded-[var(--radius)] hover:bg-surface-inset transition-colors cursor-pointer"
                            aria-label={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
                        >
                            {theme === "light" ? (
                                <svg className="w-4 h-4 text-text-muted" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
                                </svg>
                            ) : (
                                <svg className="w-4 h-4 text-text-muted" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
                                </svg>
                            )}
                        </button>
                        <button
                            onClick={() => setMobileOpen(!mobileOpen)}
                            className="p-2 rounded-[var(--radius)] hover:bg-surface-inset transition-colors cursor-pointer"
                            aria-label="Toggle menu"
                        >
                            <svg className="w-5 h-5 text-text" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                {mobileOpen ? (
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
                                ) : (
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M4 6h16M4 12h16M4 18h16" />
                                )}
                            </svg>
                        </button>
                    </div>
                </div>

                {/* Mobile menu panel */}
                {mobileOpen && (
                    <div className="sm:hidden border-t border-border py-3 flex flex-col gap-3">
                        {navLinks}
                    </div>
                )}
            </div>
        </nav>
    );
}
