"use client";

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { CapsuleListItem, getCapsules, createUnlockLink, getSession } from '@/lib/api';
import PageHeader from '@/components/ui/PageHeader';
import Card from '@/components/ui/Card';
import Button from '@/components/ui/Button';
import Badge, { statusToVariant } from '@/components/ui/Badge';
import { CapsuleCardSkeleton } from '@/components/ui/Skeleton';
import EmptyState from '@/components/ui/EmptyState';
import ErrorBanner from '@/components/ui/ErrorBanner';

export default function DashboardPage() {
    const router = useRouter();
    const [capsules, setCapsules] = useState<CapsuleListItem[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [generatedLink, setGeneratedLink] = useState<{ id: string, link: string } | null>(null);
    const [linkLoading, setLinkLoading] = useState<string | null>(null);
    const [copied, setCopied] = useState(false);

    useEffect(() => {
        checkAuthAndLoad();
    }, []);

    const checkAuthAndLoad = async () => {
        try {
            // Route Guard
            try {
                await getSession();
            } catch {
                router.push('/login');
                return;
            }

            const data = await getCapsules();
            setCapsules(data.content || []);
        } catch (err: unknown) {
            if (err instanceof Error && err.message.includes('401')) {
                router.push('/login');
            } else {
                setError(err instanceof Error ? err.message : 'Failed to load capsules');
            }
        } finally {
            setLoading(false);
        }
    };

    const handleCreateLink = async (capsuleId: string) => {
        setLinkLoading(capsuleId);
        try {
            const result = await createUnlockLink(capsuleId);
            const link = `${window.location.origin}/view?token=${result.token}`;
            setGeneratedLink({ id: capsuleId, link });
            setCopied(false);
        } catch (err: unknown) {
            alert(`Failed to create link: ${err instanceof Error ? err.message : 'Unknown error'}`);
        } finally {
            setLinkLoading(null);
        }
    };

    const handleCopyLink = async () => {
        if (!generatedLink) return;
        try {
            await navigator.clipboard.writeText(generatedLink.link);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        } catch {
            // Fallback: select the text
        }
    };

    if (loading) {
        return (
            <div className="max-w-4xl mx-auto py-4 animate-fade-in-up">
                <div className="mb-8">
                    <div className="h-8 w-48 bg-surface-inset rounded-[var(--radius)] animate-skeleton mb-2" />
                    <div className="h-4 w-32 bg-surface-inset rounded-[var(--radius)] animate-skeleton" />
                </div>
                <div className="grid gap-4">
                    <CapsuleCardSkeleton />
                    <CapsuleCardSkeleton />
                    <CapsuleCardSkeleton />
                </div>
            </div>
        );
    }

    return (
        <div className="max-w-4xl mx-auto py-4 animate-fade-in-up">
            <PageHeader
                title="Your Time Capsules"
                description={capsules.length > 0 ? `${capsules.length} capsule${capsules.length === 1 ? '' : 's'}` : undefined}
                action={
                    <Link href="/capsules/create">
                        <Button variant="primary" size="md">
                            <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
                            </svg>
                            Create Capsule
                        </Button>
                    </Link>
                }
            />

            {error && (
                <div className="mb-6">
                    <ErrorBanner message={error} onRetry={checkAuthAndLoad} />
                </div>
            )}

            {capsules.length === 0 ? (
                <Card padding="none">
                    <EmptyState
                        icon={
                            <svg className="w-12 h-12" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M20.25 7.5l-.625 10.632a2.25 2.25 0 01-2.247 2.118H6.622a2.25 2.25 0 01-2.247-2.118L3.75 7.5M10 11.25h4M3.375 7.5h17.25c.621 0 1.125-.504 1.125-1.125v-1.5c0-.621-.504-1.125-1.125-1.125H3.375c-.621 0-1.125.504-1.125 1.125v1.5c0 .621.504 1.125 1.125 1.125z" />
                            </svg>
                        }
                        title="No capsules yet"
                        description="Create your first time capsule to start preserving messages and files for the future."
                        actionLabel="Create your first capsule"
                        actionHref="/capsules/create"
                    />
                </Card>
            ) : (
                <div className="grid gap-4">
                    {capsules.map((capsule) => (
                        <Card key={capsule.id} padding="md">
                            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-start gap-4">
                                <div className="min-w-0 flex-1">
                                    <div className="flex items-center gap-2 mb-2">
                                        <h3 className="text-lg font-semibold text-text truncate">
                                            {capsule.title}
                                        </h3>
                                        <Badge variant={statusToVariant(capsule.status)}>
                                            {capsule.status}
                                        </Badge>
                                    </div>
                                    <div className="flex flex-col sm:flex-row sm:items-center gap-1 sm:gap-4 text-sm text-text-muted">
                                        <span className="flex items-center gap-1.5">
                                            <svg className="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                                <path strokeLinecap="round" strokeLinejoin="round" d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z" />
                                            </svg>
                                            Unlocks {new Date(capsule.unlockAtUtc).toLocaleString()}
                                        </span>
                                    </div>
                                </div>
                                <div className="shrink-0">
                                    <Button
                                        variant="secondary"
                                        size="sm"
                                        onClick={() => handleCreateLink(capsule.id)}
                                        isLoading={linkLoading === capsule.id}
                                    >
                                        <svg className="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                            <path strokeLinecap="round" strokeLinejoin="round" d="M13.19 8.688a4.5 4.5 0 011.242 7.244l-4.5 4.5a4.5 4.5 0 01-6.364-6.364l1.757-1.757m9.86-1.135a4.5 4.5 0 00-1.242-7.244l-4.5-4.5a4.5 4.5 0 00-6.364 6.364l1.757 1.757" />
                                        </svg>
                                        Generate Link
                                    </Button>
                                </div>
                            </div>

                            {generatedLink?.id === capsule.id && (
                                <div className="mt-4 p-3 bg-success-surface border border-success/20 rounded-[var(--radius)] text-sm">
                                    <p className="font-semibold text-success-text mb-2">Unlock link generated</p>
                                    <div className="flex items-center gap-2">
                                        <code className="flex-1 min-w-0 text-sm text-success-text break-all bg-success-surface/50 px-2 py-1 rounded">
                                            {generatedLink.link}
                                        </code>
                                        <button
                                            onClick={handleCopyLink}
                                            className="shrink-0 text-sm font-medium text-success-text hover:underline cursor-pointer"
                                        >
                                            {copied ? 'Copied!' : 'Copy'}
                                        </button>
                                    </div>
                                </div>
                            )}
                        </Card>
                    ))}
                </div>
            )}
        </div>
    );
}
