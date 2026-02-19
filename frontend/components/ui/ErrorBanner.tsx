interface ErrorBannerProps {
    message: string;
    onRetry?: () => void;
}

export default function ErrorBanner({ message, onRetry }: ErrorBannerProps) {
    return (
        <div className="bg-danger-surface border border-danger/20 text-danger-text rounded-[var(--radius)] px-4 py-3 flex items-start gap-3">
            <svg
                className="h-5 w-5 shrink-0 mt-0.5"
                xmlns="http://www.w3.org/2000/svg"
                viewBox="0 0 20 20"
                fill="currentColor"
                aria-hidden="true"
            >
                <path
                    fillRule="evenodd"
                    d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.28 7.22a.75.75 0 00-1.06 1.06L8.94 10l-1.72 1.72a.75.75 0 101.06 1.06L10 11.06l1.72 1.72a.75.75 0 101.06-1.06L11.06 10l1.72-1.72a.75.75 0 00-1.06-1.06L10 8.94 8.28 7.22z"
                    clipRule="evenodd"
                />
            </svg>
            <div className="flex-1 min-w-0">
                <p className="text-sm">{message}</p>
            </div>
            {onRetry && (
                <button
                    onClick={onRetry}
                    className="shrink-0 text-sm font-medium underline underline-offset-2 hover:no-underline cursor-pointer"
                >
                    Retry
                </button>
            )}
        </div>
    );
}
