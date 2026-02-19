import Button from "./Button";

interface EmptyStateProps {
    icon?: React.ReactNode;
    title: string;
    description?: string;
    actionLabel?: string;
    onAction?: () => void;
    actionHref?: string;
}

export default function EmptyState({
    icon,
    title,
    description,
    actionLabel,
    onAction,
    actionHref,
}: EmptyStateProps) {
    return (
        <div className="flex flex-col items-center justify-center py-16 px-6 text-center">
            {icon && (
                <div className="mb-4 text-text-faint">{icon}</div>
            )}
            <h3 className="text-lg font-semibold text-text mb-1">{title}</h3>
            {description && (
                <p className="text-text-muted text-sm max-w-sm mb-6">{description}</p>
            )}
            {actionLabel && actionHref && (
                <a href={actionHref}>
                    <Button variant="primary" size="md">
                        {actionLabel}
                    </Button>
                </a>
            )}
            {actionLabel && onAction && !actionHref && (
                <Button variant="primary" size="md" onClick={onAction}>
                    {actionLabel}
                </Button>
            )}
        </div>
    );
}
