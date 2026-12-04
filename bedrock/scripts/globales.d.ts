// La consola existe en el motor de scripts de Bedrock, pero no está en lib ES2023.
declare const console: {
  log(...a: unknown[]): void;
  info(...a: unknown[]): void;
  warn(...a: unknown[]): void;
  error(...a: unknown[]): void;
};
