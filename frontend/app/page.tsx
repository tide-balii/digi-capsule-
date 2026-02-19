import Link from "next/link";

export default function Home() {
  return (
    <div className="flex flex-col items-center justify-center min-h-[70vh] text-center animate-fade-in-up">
      {/* Hero */}
      <div className="relative mb-8">
        <div className="w-20 h-20 rounded-2xl bg-primary/10 border-2 border-primary/20 flex items-center justify-center mx-auto mb-6">
          <svg
            className="w-10 h-10 text-primary"
            fill="none"
            viewBox="0 0 24 24"
            stroke="currentColor"
            strokeWidth={1.5}
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
            />
          </svg>
        </div>
        <h1 className="text-4xl sm:text-5xl lg:text-6xl font-bold text-text tracking-tight mb-4">
          Digi Capsule
        </h1>
        <p className="text-lg sm:text-xl text-text-muted max-w-md mx-auto leading-relaxed">
          Securely store messages and files for the future. Unlock them when the time is right.
        </p>
      </div>

      {/* CTAs */}
      <div className="flex flex-col sm:flex-row gap-3">
        <Link
          href="/register"
          className="
            inline-flex items-center justify-center
            px-8 py-3
            bg-primary text-primary-foreground
            font-medium text-base
            rounded-[var(--radius)]
            hover:bg-primary-hover
            shadow-md hover:shadow-lg
            transition-all duration-200
          "
        >
          Get Started
        </Link>
        <Link
          href="/login"
          className="
            inline-flex items-center justify-center
            px-8 py-3
            bg-surface-raised text-text
            font-medium text-base
            border border-border
            rounded-[var(--radius)]
            hover:bg-surface-inset hover:border-border-strong
            shadow-sm
            transition-all duration-200
          "
        >
          Login
        </Link>
      </div>

      {/* Features hint */}
      <div className="mt-16 grid sm:grid-cols-3 gap-6 max-w-2xl w-full">
        {[
          {
            title: "Seal it",
            desc: "Write a message, attach files, and lock your capsule.",
          },
          {
            title: "Set the date",
            desc: "Choose when your capsule unlocks — days, months, or years.",
          },
          {
            title: "Share the key",
            desc: "Send a one-time unlock link to your recipient.",
          },
        ].map((item) => (
          <div
            key={item.title}
            className="text-center px-4 py-5 rounded-[var(--radius-lg)] bg-surface-raised border border-border"
          >
            <h3 className="font-semibold text-text mb-1">{item.title}</h3>
            <p className="text-sm text-text-muted">{item.desc}</p>
          </div>
        ))}
      </div>
    </div>
  );
}
