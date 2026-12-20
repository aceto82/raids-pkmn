export function loadEnv(): Record<string, string | undefined>;
export function provisionKeycloak(
  env?: Record<string, string | undefined>,
): Promise<void>;