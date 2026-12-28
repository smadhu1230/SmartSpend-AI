// Only the cloud demo build sets this flag. Local CRUD stays enabled.
export const publicDemo = import.meta.env.VITE_PUBLIC_DEMO === "true";
