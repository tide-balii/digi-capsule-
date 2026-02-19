"use client";

import { useEffect, useState, Suspense } from 'react';
import { useSearchParams } from 'next/navigation';
import { unlockCapsule, getPublicDownloadUrl, CapsuleResponsePublic } from '@/lib/api';
import Card from '@/components/ui/Card';
import Button from '@/components/ui/Button';
import { Skeleton } from '@/components/ui/Skeleton';

function UnlockView() {
    const searchParams = useSearchParams();
    const token = searchParams.get('token');

    const [capsule, setCapsule] = useState<CapsuleResponsePublic | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        if (!token) {
            if (!capsule) {
                setError("Invalid link (missing token)");
                setLoading(false);
            }
            return;
        }

        const load = async () => {
            try {
                const data = await unlockCapsule(token);
                setCapsule(data);

                // Clean URL hygiene
                const newUrl = window.location.pathname;
                window.history.replaceState({}, '', newUrl);
            } catch (err: unknown) {
                setError(err instanceof Error ? err.message : 'Failed to unlock capsule. It might not be available yet, or the token is invalid/expired.');
            } finally {
                setLoading(false);
            }
        };
        load();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [token]);

    // Fix: Need persistent token for download button
    const [activeToken, setActiveToken] = useState<string>('');

    useEffect(() => {
        if (token) setActiveToken(token);
    }, [token]);

    const safeDownload = async (attachmentId: string) => {
        if (!activeToken) return;
        try {
            const { downloadUrl } = await getPublicDownloadUrl(activeToken, attachmentId);
            window.open(downloadUrl, '_blank');
        } catch (err: unknown) {
            alert('Download failed: ' + (err instanceof Error ? err.message : 'Unknown error'));
        }
    };

    /* ===== Loading State ===== */
    if (loading) {
        return (
            <div className="max-w-2xl mx-auto mt-12 px-4 animate-fade-in-up">
                <Card padding="lg" className="text-center">
                    <div className="py-8">
                        <div className="w-16 h-16 rounded-full bg-primary/10 border-2 border-primary/20 flex items-center justify-center mx-auto mb-6">
                            <svg className="w-8 h-8 text-primary animate-spin" fill="none" viewBox="0 0 24 24">
                                <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                                <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
                            </svg>
                        </div>
                        <h2 className="text-xl font-semibold text-text mb-2">Unlocking Time Capsule</h2>
                        <p className="text-text-muted">Please wait while we retrieve your capsule...</p>
                    </div>
                </Card>
            </div>
        );
    }

    /* ===== Error / Locked State ===== */
    if (error) {
        return (
            <div className="max-w-lg mx-auto mt-20 px-4 animate-fade-in-up">
                <Card padding="lg" className="text-center">
                    <div className="py-4">
                        <div className="w-16 h-16 rounded-full bg-danger-surface border-2 border-danger/20 flex items-center justify-center mx-auto mb-6">
                            <svg className="w-8 h-8 text-danger" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M16.5 10.5V6.75a4.5 4.5 0 10-9 0v3.75m-.75 11.25h10.5a2.25 2.25 0 002.25-2.25v-6.75a2.25 2.25 0 00-2.25-2.25H6.75a2.25 2.25 0 00-2.25 2.25v6.75a2.25 2.25 0 002.25 2.25z" />
                            </svg>
                        </div>
                        <h1 className="text-2xl font-bold text-text mb-3">Capsule Locked</h1>
                        <p className="text-text-muted max-w-sm mx-auto">{error}</p>
                    </div>
                </Card>
            </div>
        );
    }

    if (!capsule) return null;

    /* ===== Unlocked Capsule ===== */
    return (
        <div className="max-w-2xl mx-auto mt-8 sm:mt-12 px-4 animate-capsule-reveal">
            <Card padding="none" className="overflow-hidden">
                {/* Header band */}
                <div className="bg-primary/5 border-b border-border px-6 sm:px-8 py-5">
                    <div className="flex items-center gap-2 mb-3">
                        <div className="w-6 h-6 rounded-full bg-success flex items-center justify-center">
                            <svg className="w-3.5 h-3.5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={3}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" />
                            </svg>
                        </div>
                        <span className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                            Time Capsule Unlocked
                        </span>
                    </div>
                    <h1 className="text-3xl sm:text-4xl font-serif font-bold text-text leading-tight">
                        {capsule.title}
                    </h1>
                    <p className="text-sm text-text-muted mt-2">
                        Opened on {new Date().toLocaleDateString('en-CA', {
                            year: 'numeric',
                            month: 'long',
                            day: 'numeric',
                        })}
                    </p>
                </div>

                {/* Body */}
                <div className="px-6 sm:px-8 py-6 sm:py-8">
                    <div className="text-base sm:text-lg leading-relaxed text-text whitespace-pre-wrap">
                        {capsule.bodyText}
                    </div>
                </div>

                {/* Attachments */}
                {capsule.attachments && capsule.attachments.length > 0 && (
                    <div className="border-t border-border px-6 sm:px-8 py-5 bg-surface-inset/50">
                        <h3 className="text-sm font-semibold text-text mb-3 flex items-center gap-2">
                            <svg className="w-4 h-4 text-text-muted" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M18.375 12.739l-7.693 7.693a4.5 4.5 0 01-6.364-6.364l10.94-10.94A3 3 0 1119.5 7.372L8.552 18.32m.009-.01l-.01.01m5.699-9.941l-7.81 7.81a1.5 1.5 0 002.112 2.13" />
                            </svg>
                            Attachments ({capsule.attachments.length})
                        </h3>
                        <ul className="space-y-2">
                            {capsule.attachments.map(att => (
                                <li
                                    key={att.id}
                                    className="flex items-center justify-between bg-surface-raised rounded-[var(--radius)] border border-border px-4 py-3"
                                >
                                    <div className="flex items-center gap-3 min-w-0">
                                        <div className="w-8 h-8 rounded-[var(--radius-sm)] bg-primary/10 flex items-center justify-center shrink-0">
                                            <svg className="w-4 h-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                                <path strokeLinecap="round" strokeLinejoin="round" d="M19.5 14.25v-2.625a3.375 3.375 0 00-3.375-3.375h-1.5A1.125 1.125 0 0113.5 7.125v-1.5a3.375 3.375 0 00-3.375-3.375H8.25m2.25 0H5.625c-.621 0-1.125.504-1.125 1.125v17.25c0 .621.504 1.125 1.125 1.125h12.75c.621 0 1.125-.504 1.125-1.125V11.25a9 9 0 00-9-9z" />
                                            </svg>
                                        </div>
                                        <span className="text-sm text-text truncate">
                                            {att.originalFilename}
                                        </span>
                                    </div>
                                    <Button
                                        variant="ghost"
                                        size="sm"
                                        onClick={() => safeDownload(att.id)}
                                    >
                                        <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                            <path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5M16.5 12L12 16.5m0 0L7.5 12m4.5 4.5V3" />
                                        </svg>
                                        Download
                                    </Button>
                                </li>
                            ))}
                        </ul>
                    </div>
                )}
            </Card>

            {/* Branding footer */}
            <p className="text-center text-xs text-text-faint mt-6">
                This capsule was created with Digi Capsule
            </p>
        </div>
    );
}

export default function ViewPage() {
    return (
        <Suspense fallback={
            <div className="max-w-2xl mx-auto mt-12 px-4 space-y-4">
                <Skeleton className="h-8 w-48 mx-auto" />
                <Skeleton className="h-4 w-32 mx-auto" />
            </div>
        }>
            <UnlockView />
        </Suspense>
    );
}
