"use client";

import { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { createCapsule, getPresignedUploadUrl, uploadFileToUrl, getSession } from '@/lib/api';
import Card from '@/components/ui/Card';
import { Input, Textarea } from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import ErrorBanner from '@/components/ui/ErrorBanner';
import PageHeader from '@/components/ui/PageHeader';

export default function CreateCapsulePage() {
    const router = useRouter();
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');

    const [title, setTitle] = useState('');
    const [message, setMessage] = useState('');
    const [unlockAt, setUnlockAt] = useState(() => {
        const d = new Date();
        d.setHours(d.getHours() + 1);
        return d.toISOString().slice(0, 16);
    });
    const [file, setFile] = useState<File | null>(null);

    useEffect(() => {
        getSession().catch(() => router.push('/login'));
    }, []);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            const capsule = await createCapsule({
                title,
                bodyText: message,
                unlockAtUtc: new Date(unlockAt).toISOString(),
            });

            if (file && capsule.id) {
                const presign = await getPresignedUploadUrl(capsule.id, file.name, file.type);
                await uploadFileToUrl(presign.uploadUrl, file);
            }

            router.push('/dashboard');
        } catch (err: unknown) {
            console.error(err);
            setError(err instanceof Error ? err.message : 'Failed to create capsule');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="max-w-xl mx-auto py-4 animate-fade-in-up">
            <PageHeader
                title="Create New Capsule"
                description="Seal a message and optional attachment for future delivery."
            />

            {error && (
                <div className="mb-6">
                    <ErrorBanner message={error} />
                </div>
            )}

            <Card padding="lg">
                <form onSubmit={handleSubmit} className="space-y-6">
                    <Input
                        label="Title"
                        type="text"
                        id="capsule-title"
                        required
                        value={title}
                        onChange={e => setTitle(e.target.value)}
                        placeholder="e.g. Birthday Surprise 2030"
                    />

                    <Textarea
                        label="Message"
                        id="capsule-message"
                        required
                        rows={5}
                        value={message}
                        onChange={e => setMessage(e.target.value)}
                        placeholder="Write your message here..."
                    />

                    <Input
                        label="Unlock Date and Time"
                        type="datetime-local"
                        id="capsule-unlock"
                        required
                        value={unlockAt}
                        onChange={e => setUnlockAt(e.target.value)}
                        hint="The capsule will remain sealed until this date"
                    />

                    <div>
                        <label className="block text-sm font-medium text-text mb-1.5">
                            Attachment (optional)
                        </label>
                        <div className="relative">
                            <input
                                type="file"
                                onChange={e => setFile(e.target.files?.[0] || null)}
                                className="
                                    w-full text-sm text-text-muted
                                    file:mr-4 file:py-2.5 file:px-4
                                    file:rounded-[var(--radius)] file:border file:border-border
                                    file:text-sm file:font-medium
                                    file:bg-surface-raised file:text-text
                                    hover:file:bg-surface-inset
                                    file:cursor-pointer
                                    file:transition-colors
                                "
                            />
                        </div>
                        {file && (
                            <div className="mt-2 flex items-center gap-2 text-sm text-text-muted">
                                <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M18.375 12.739l-7.693 7.693a4.5 4.5 0 01-6.364-6.364l10.94-10.94A3 3 0 1119.5 7.372L8.552 18.32m.009-.01l-.01.01m5.699-9.941l-7.81 7.81a1.5 1.5 0 002.112 2.13" />
                                </svg>
                                <span className="truncate">{file.name}</span>
                                <span className="text-text-faint">
                                    ({(file.size / 1024).toFixed(1)} KB)
                                </span>
                                <button
                                    type="button"
                                    onClick={() => setFile(null)}
                                    className="text-danger hover:underline text-xs cursor-pointer"
                                >
                                    Remove
                                </button>
                            </div>
                        )}
                    </div>

                    <div className="flex justify-end gap-3 pt-4 border-t border-border">
                        <Button
                            type="button"
                            variant="ghost"
                            size="md"
                            onClick={() => router.back()}
                        >
                            Cancel
                        </Button>
                        <Button
                            type="submit"
                            variant="primary"
                            size="md"
                            isLoading={loading}
                        >
                            <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                                <path strokeLinecap="round" strokeLinejoin="round" d="M16.5 10.5V6.75a4.5 4.5 0 10-9 0v3.75m-.75 11.25h10.5a2.25 2.25 0 002.25-2.25v-6.75a2.25 2.25 0 00-2.25-2.25H6.75a2.25 2.25 0 00-2.25 2.25v6.75a2.25 2.25 0 002.25 2.25z" />
                            </svg>
                            {loading ? 'Sealing...' : 'Seal Capsule'}
                        </Button>
                    </div>
                </form>
            </Card>
        </div>
    );
}
