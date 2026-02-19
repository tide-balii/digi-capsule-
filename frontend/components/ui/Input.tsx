import { InputHTMLAttributes, TextareaHTMLAttributes, forwardRef } from "react";

/* ===== Shared field wrapper ===== */

interface FieldWrapperProps {
    label?: string;
    error?: string;
    hint?: string;
    htmlFor?: string;
    children: React.ReactNode;
}

function FieldWrapper({ label, error, hint, htmlFor, children }: FieldWrapperProps) {
    return (
        <div>
            {label && (
                <label
                    htmlFor={htmlFor}
                    className="block text-sm font-medium text-text mb-1.5"
                >
                    {label}
                </label>
            )}
            {children}
            {error && (
                <p className="mt-1.5 text-sm text-danger">{error}</p>
            )}
            {hint && !error && (
                <p className="mt-1.5 text-sm text-text-faint">{hint}</p>
            )}
        </div>
    );
}

/* ===== Input ===== */

const inputBaseStyles = `
  block w-full rounded-[var(--radius)] border border-border
  bg-surface-raised text-text
  px-3.5 py-2.5 text-sm
  placeholder:text-text-faint
  hover:border-border-strong
  focus:outline-none focus:ring-2 focus:ring-ring/30 focus:border-primary
  disabled:opacity-50 disabled:cursor-not-allowed
  transition-colors duration-150
`;

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
    label?: string;
    error?: string;
    hint?: string;
}

const Input = forwardRef<HTMLInputElement, InputProps>(
    ({ label, error, hint, id, className = "", ...props }, ref) => {
        return (
            <FieldWrapper label={label} error={error} hint={hint} htmlFor={id}>
                <input
                    ref={ref}
                    id={id}
                    className={`${inputBaseStyles} ${error ? "border-danger focus:ring-danger/30" : ""} ${className}`}
                    {...props}
                />
            </FieldWrapper>
        );
    }
);
Input.displayName = "Input";

/* ===== Textarea ===== */

interface TextareaProps extends TextareaHTMLAttributes<HTMLTextAreaElement> {
    label?: string;
    error?: string;
    hint?: string;
}

const Textarea = forwardRef<HTMLTextAreaElement, TextareaProps>(
    ({ label, error, hint, id, className = "", ...props }, ref) => {
        return (
            <FieldWrapper label={label} error={error} hint={hint} htmlFor={id}>
                <textarea
                    ref={ref}
                    id={id}
                    className={`${inputBaseStyles} resize-y min-h-[100px] ${error ? "border-danger focus:ring-danger/30" : ""} ${className}`}
                    {...props}
                />
            </FieldWrapper>
        );
    }
);
Textarea.displayName = "Textarea";

export { Input, Textarea };
