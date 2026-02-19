interface SkeletonProps {
    className?: string;
}

/** A single skeleton line/block. Combine for card or page layouts. */
export function Skeleton({ className = "" }: SkeletonProps) {
    return (
        <div
            className={`animate-skeleton rounded-[var(--radius)] bg-surface-inset ${className}`}
            aria-hidden="true"
        />
    );
}

/** Pre-composed skeleton for a capsule card on the dashboard. */
export function CapsuleCardSkeleton() {
    return (
        <div className="bg-surface-raised border border-border rounded-[var(--radius-lg)] p-6">
            <div className="flex justify-between items-start">
                <div className="space-y-3 flex-1">
                    <Skeleton className="h-5 w-2/5" />
                    <Skeleton className="h-4 w-1/4" />
                    <Skeleton className="h-4 w-1/3" />
                </div>
                <Skeleton className="h-8 w-28 ml-4" />
            </div>
        </div>
    );
}
