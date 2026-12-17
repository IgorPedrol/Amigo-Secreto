export function CardSnowCap() {
  return (
    <svg
      className="card-snow-cap"
      viewBox="0 0 420 38"
      preserveAspectRatio="none"
      fill="none"
      aria-hidden="true"
    >
      {/* Sombra suave sob a camada de neve */}
      <path
        d="M0 24 C0 9 11 0 28 0 H392 C409 0 420 9 420 24 C408 32 396 22 380 25 C360 29 348 16 324 21 C300 26 286 35 262 28 C240 21 224 14 198 22 C174 30 156 36 132 26 C110 17 94 25 72 29 C50 33 36 18 18 25 C10 28 4 27 0 24 Z"
        fill="rgba(22, 46, 27, 0.28)"
        transform="translate(0, 3)"
      />
      {/* Camada principal de neve acumulada */}
      <path
        d="M0 22 C0 8 11 0 28 0 H392 C409 0 420 8 420 22 C408 30 396 20 380 23 C360 27 348 14 324 19 C300 24 286 33 262 26 C240 19 224 12 198 20 C174 28 156 34 132 24 C110 15 94 23 72 27 C50 31 36 16 18 23 C10 26 4 25 0 22 Z"
        fill="#f6f1e4"
      />
      {/* Brilho suave no topo da neve */}
      <path
        d="M28 2 H392 C404 2 414 7 417 15 C406 11 392 12 376 14 C346 18 328 9 298 13 C266 17 244 8 210 12 C174 16 148 9 116 13 C82 17 56 8 24 13 C12 15 6 16 3 15 C6 7 16 2 28 2 Z"
        fill="#ffffff"
        opacity="0.72"
      />
    </svg>
  );
}
