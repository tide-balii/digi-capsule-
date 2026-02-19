export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080';

export interface User {
    id: string;
    email: string;
}

export interface SimpleResponse {
    ok: boolean;
    message?: string;
}

export interface CapsuleListItem {
    id: string;
    title: string;
    unlockAtUtc: string;
    status: string;
}

export interface Capsule {
    id: string;
    title: string;
    bodyText: string;
    unlockAtUtc: string;
    status: string;
    attachments?: Attachment[];
    createdAt: string;
}

export interface Attachment {
    id: string;
    originalFilename: string;
    mimeType: string;
    sizeBytes: number;
}

export interface CreateCapsuleRequest {
    title: string;
    bodyText: string;
    unlockAtUtc: string;
}

export interface PresignUploadResponse {
    uploadUrl: string;
    storageKey: string;
    fileId: string;
}

export interface UnlockLinkResponse {
    token: string;
    url?: string;
    expiresAt: string;
}

export interface CapsuleResponsePublic {
    id: string;
    title: string;
    bodyText: string;
    unlockAtUtc: string;
    status: string;
    attachments: Attachment[];
}

// Helper to handle requests with credentials
async function request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
    const headers: HeadersInit = {
        'Content-Type': 'application/json',
        ...options.headers as Record<string, string>,
    };

    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
        ...options,
        headers,
        credentials: 'include', // Important: Send cookies
        cache: options.cache || 'no-store', // Default to no-store for safety
    });

    if (!response.ok) {
        if (response.status === 401) {
            console.warn(`[API] 401 Unauthorized at ${endpoint}`);
            // For getSession, we might want to just return { ok: false } if the caller handles it,
            // but for a generic request wrapper, throwing with a clean error is standard.
        }

        const errorText = await response.text();
        let errorMessage = `API Error: ${response.status}`;

        if (errorText && errorText.trim().length > 0) {
            try {
                const jsonError = JSON.parse(errorText);
                // Prioritize "message" or "error" fields from backend
                const backendMsg = jsonError.message || jsonError.error;
                if (backendMsg) {
                    errorMessage = `${errorMessage}: ${backendMsg}`;
                }
            } catch {
                console.error('[API] Failed to parse error response JSON', errorText);
                errorMessage = `${errorMessage} - ${errorText.substring(0, 100)}`;
            }
        } else {
            console.warn(`[API] ${response.status} error with empty body at ${endpoint}`);
        }
        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return {} as T;
    }

    try {
        return await response.json();
    } catch (e) {
        console.warn('[API] Failed to parse success response JSON', e);
        return {} as T;
    }
}

// Auth
export async function register(email: string, password: string): Promise<SimpleResponse> {
    return request<SimpleResponse>('/api/v1/auth/register', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
    });
}

export async function login(email: string, password: string): Promise<SimpleResponse> {
    return request<SimpleResponse>('/api/v1/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
    });
}

export async function logout(): Promise<SimpleResponse> {
    return request<SimpleResponse>('/api/v1/auth/logout', {
        method: 'POST',
    });
}

export async function getSession(): Promise<{ ok: boolean, message: string }> {
    // Or call /users/me
    return request<{ ok: boolean, message: string }>('/api/v1/auth/session');
}

// Capsules
export async function getCapsules(): Promise<{ content: CapsuleListItem[] }> {
    return request<{ content: CapsuleListItem[] }>('/api/v1/capsules');
}

export async function createCapsule(capsule: CreateCapsuleRequest): Promise<Capsule> {
    return request<Capsule>('/api/v1/capsules', {
        method: 'POST',
        body: JSON.stringify(capsule),
    });
}

// Attachments
export async function getPresignedUploadUrl(capsuleId: string, filename: string, contentType: string): Promise<PresignUploadResponse> {
    return request<PresignUploadResponse>(`/api/v1/capsules/${capsuleId}/attachments/presign-upload`, {
        method: 'POST',
        body: JSON.stringify({ filename, contentType }),
    });
}

export async function uploadFileToUrl(url: string, file: File) {
    // This goes to MinIO/S3 directly, NOT our backend.
    // Cookies/Credentials might interfere if MinIO doesn't support them or CORS is strict there.
    // Usually safe to exclude credentials for the signed URL PUT unless required.
    // The current request wrapper uses credentials='include' by default for backend.
    // But this function uses raw fetch.
    const response = await fetch(url, {
        method: 'PUT',
        body: file,
        headers: {
            'Content-Type': file.type,
        },
        // No credentials for S3 presigned url usually
    });
    if (!response.ok) {
        throw new Error(`Failed to upload file to storage: ${response.statusText}`);
    }
}

// Unlock Links
export async function createUnlockLink(capsuleId: string, recipientEmail?: string): Promise<UnlockLinkResponse> {
    return request<UnlockLinkResponse>(`/api/v1/capsules/${capsuleId}/unlock-link`, {
        method: 'POST',
        body: JSON.stringify({
            recipientEmail: recipientEmail,
            ttlHours: 24
        }),
    });
}

// Public Unlock
export async function unlockCapsule(token: string): Promise<CapsuleResponsePublic> {
    return request<CapsuleResponsePublic>(`/api/v1/unlock?token=${token}`, {
        // Ensure this is cached aggressively as 'no-store' via default
    });
}

export async function getPublicDownloadUrl(token: string, attachmentId: string): Promise<{ downloadUrl: string }> {
    return request<{ downloadUrl: string }>(`/api/v1/unlock/attachments/${attachmentId}/download-url?token=${token}`);
}
