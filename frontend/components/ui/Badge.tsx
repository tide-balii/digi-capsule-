type BadgeVariant = "default" | "sealed" | "unlocked" | "expired" | "pending";

interface BadgeProps {
    variant?: BadgeVariant;
    children: React.ReactNode;
    className?: string;
}

const variantStyles: Record<BadgeVariant, string> = {
    default: "bg-surface-inset text-text-muted border-border",
    sealed: "bg-primary/10 text-primary border-primary/20",
    unlocked: "bg-success-surface text-success-text border-success/20",
    expired: "bg-danger-surface text-danger-text border-danger/20",
    pending: "bg-accent/15 text-accent-foreground border-accent/25",
};

/** Maps capsule status strings from the API to badge variants. */
export function statusToVariant(status: string): BadgeVariant {
    switch (status.toUpperCase()) {
        case "SEALED":
            return "sealed";
        case "UNLOCKED":
            return "unlocked";
        case "EXPIRED":
            return "expired";
        case "PENDING":
            return "pending";
        default:
            return "default";
    }
}

export default function Badge({
    variant = "default",
    children,
    className = "",
}: BadgeProps) {
    return (
        <span
            className={`
        inline-flex items-center
        px-2.5 py-0.5
        text-xs font-semibold
        rounded-full
        border
        ${variantStyles[variant]}
        ${className}
      `}
        >
            {children}
        </span>
    );
}
