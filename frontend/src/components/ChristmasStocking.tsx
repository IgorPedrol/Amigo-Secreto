export type StockingThemeId =
  | 'classic-red'
  | 'emerald-tree'
  | 'candy-cane'
  | 'midnight-snow'
  | 'ginger-cocoa'
  | 'royal-gold';

const ALL_THEMES: readonly StockingThemeId[] = [
  'classic-red',
  'emerald-tree',
  'candy-cane',
  'midnight-snow',
  'ginger-cocoa',
  'royal-gold',
];

interface StockingPalette {
  body: string;
  bodyShade: string;
  cuff: string;
  cuffShadow: string;
  heelToe: string;
  accent: string;
  loop: string;
}

const PALETTES: Record<StockingThemeId, StockingPalette> = {
  'classic-red': {
    body: '#c82838',
    bodyShade: '#9a1b28',
    cuff: '#faf4e8',
    cuffShadow: '#e2d5bf',
    heelToe: '#f3e7d2',
    accent: '#f5db9f',
    loop: '#e6c17a',
  },
  'emerald-tree': {
    body: '#1c7c54',
    bodyShade: '#135a3c',
    cuff: '#faf4e8',
    cuffShadow: '#dfd2bc',
    heelToe: '#c82838',
    accent: '#f5db9f',
    loop: '#d63443',
  },
  'candy-cane': {
    body: '#faf4e8',
    bodyShade: '#e8dcc8',
    cuff: '#1e7a52',
    cuffShadow: '#145539',
    heelToe: '#c82838',
    accent: '#c82838',
    loop: '#e6c17a',
  },
  'midnight-snow': {
    body: '#1d4473',
    bodyShade: '#122c4d',
    cuff: '#f2f7fc',
    cuffShadow: '#cddae8',
    heelToe: '#8cb8e8',
    accent: '#f5db9f',
    loop: '#e6c17a',
  },
  'ginger-cocoa': {
    body: '#a85f2e',
    bodyShade: '#7c431e',
    cuff: '#faf4e8',
    cuffShadow: '#e1d3be',
    heelToe: '#c82838',
    accent: '#faf4e8',
    loop: '#2a9d68',
  },
  'royal-gold': {
    body: '#7a1f36',
    bodyShade: '#541223',
    cuff: '#e6c17a',
    cuffShadow: '#c1994d',
    heelToe: '#d4a957',
    accent: '#fff3d1',
    loop: '#f5db9f',
  },
};

export function resolveStockingTheme(
  queryParam: string | null,
  token: string | null
): StockingThemeId {
  if (queryParam && (ALL_THEMES as readonly string[]).includes(queryParam)) {
    return queryParam as StockingThemeId;
  }

  if (!token) return 'classic-red';

  // Formato v3 Base62 alfanumérico: prefixo "30".."35" (autenticado via AES-GCM AAD)
  const v3Match = token.trim().match(/^3([0-5])[0-9A-Za-z]+$/);
  if (v3Match?.[1]) {
    const index = Number(v3Match[1]);
    if (ALL_THEMES[index]) return ALL_THEMES[index];
  }

  // Formato v2 binário legado: byte 0 = (0x20 | styleIndex)
  const v2Theme = extractV2ThemeFromToken(token);
  if (v2Theme) return v2Theme;

  let hash = 0;
  for (let i = 0; i < token.length; i++) {
    hash = (hash * 31 + token.charCodeAt(i)) >>> 0;
  }
  return ALL_THEMES[hash % ALL_THEMES.length];
}

function extractV2ThemeFromToken(token: string): StockingThemeId | null {
  try {
    const clean = token.trim();
    if (clean.length < 2) return null;
    const base64 = clean.slice(0, 4).replace(/-/g, '+').replace(/_/g, '/').padEnd(4, '=');
    const firstByte = window.atob(base64).charCodeAt(0);
    if ((firstByte & 0xf0) === 0x20) {
      const index = firstByte & 0x0f;
      return ALL_THEMES[index] ?? null;
    }
    return null;
  } catch {
    return null;
  }
}

interface ChristmasStockingProps {
  theme: StockingThemeId;
  isRummaging: boolean;
}

export function ChristmasStocking({ theme, isRummaging }: ChristmasStockingProps) {
  const p = PALETTES[theme];
  const clipId = `stocking-clip-${theme}`;

  return (
    <div className={`stocking-stage ${isRummaging ? 'is-rummaging' : ''}`} aria-hidden="true">
      {/* Estrelinhas que saltam da abertura da meia durante o vasculhar */}
      <div className="rummage-sparks">
        <span className="rummage-spark spark-1" />
        <span className="rummage-spark spark-2" />
        <span className="rummage-spark spark-3" />
        <span className="rummage-spark spark-4" />
        <span className="rummage-spark spark-5" />
      </div>

      <svg className="stocking-svg" viewBox="0 0 180 200" fill="none">
        <defs>
          <clipPath id={clipId}>
            <path d="M56 44 H126 V112 C126 124 122 134 114 142 L94 160 C74 178 44 176 32 158 C20 140 26 116 44 104 L56 96 Z" />
          </clipPath>
        </defs>

        {/* Alça para pendurar */}
        <path
          d="M116 26 C128 8 144 14 134 32"
          stroke={p.loop}
          strokeWidth="6"
          strokeLinecap="round"
          fill="none"
        />

        {/* Corpo principal da meia */}
        <path
          d="M56 44 H126 V112 C126 124 122 134 114 142 L94 160 C74 178 44 176 32 158 C20 140 26 116 44 104 L56 96 Z"
          fill={p.body}
          stroke="rgba(0,0,0,0.18)"
          strokeWidth="2"
        />

        {/* Desenhos internos recortados no formato da meia */}
        <g clipPath={`url(#${clipId})`}>
          {/* Sombra lateral suave */}
          <path d="M108 40 H134 V178 H108 Z" fill={p.bodyShade} opacity="0.35" />

          {/* Calcanhar */}
          <circle cx="122" cy="126" r="22" fill={p.heelToe} />

          {/* Ponta do pé */}
          <circle cx="38" cy="144" r="26" fill={p.heelToe} />

          {/* Padrão específico de cada tema */}
          {theme === 'classic-red' && (
            <g stroke={p.accent} strokeWidth="2.8" strokeLinecap="round">
              {/* Floco de neve */}
              <line x1="90" y1="68" x2="90" y2="104" />
              <line x1="72" y1="86" x2="108" y2="86" />
              <line x1="77" y1="73" x2="103" y2="99" />
              <line x1="103" y1="73" x2="77" y2="99" />
              <circle cx="90" cy="86" r="4" fill={p.accent} />
            </g>
          )}

          {theme === 'emerald-tree' && (
            <g>
              {/* Árvore de Natal dourada/verde claro */}
              <polygon points="90,62 72,84 108,84" fill="#2aa872" />
              <polygon points="90,74 68,100 112,100" fill="#2aa872" />
              <rect x="86" y="100" width="8" height="10" rx="2" fill="#8c542c" />
              <circle cx="90" cy="60" r="4.5" fill={p.accent} />
              <circle cx="82" cy="88" r="2.8" fill="#ef4757" />
              <circle cx="97" cy="92" r="2.8" fill={p.accent} />
            </g>
          )}

          {theme === 'candy-cane' && (
            <g stroke={p.accent} strokeWidth="11" opacity="0.9">
              <line x1="36" y1="54" x2="140" y2="96" />
              <line x1="36" y1="84" x2="140" y2="126" />
              <line x1="20" y1="108" x2="128" y2="152" />
            </g>
          )}

          {theme === 'midnight-snow' && (
            <g fill={p.accent}>
              {/* Lua crescente + estrelinhas */}
              <path d="M96 70 A14 14 0 1 0 96 98 A10 10 0 1 1 96 70 Z" />
              <circle cx="72" cy="70" r="2.5" />
              <circle cx="106" cy="84" r="3" />
              <circle cx="80" cy="108" r="2.5" />
              <circle cx="98" cy="112" r="2" />
            </g>
          )}

          {theme === 'ginger-cocoa' && (
            <g>
              {/* Glacê ondulado + coração */}
              <path
                d="M52 72 Q62 82 72 72 T92 72 T112 72 T132 72"
                stroke={p.accent}
                strokeWidth="4"
                strokeLinecap="round"
                fill="none"
              />
              <circle cx="76" cy="96" r="4.5" fill="#d63443" />
              <circle cx="92" cy="96" r="4.5" fill="#2a9d68" />
              <circle cx="108" cy="96" r="4.5" fill="#f5db9f" />
            </g>
          )}

          {theme === 'royal-gold' && (
            <g fill={p.accent}>
              {/* Estrela de Belém */}
              <path d="M90 64 L94 82 L112 86 L94 90 L90 108 L86 90 L68 86 L86 82 Z" />
              <circle cx="72" cy="68" r="2.2" opacity="0.8" />
              <circle cx="108" cy="104" r="2.2" opacity="0.8" />
            </g>
          )}
        </g>

        {/* Punho fofinho no topo da meia */}
        <g className="stocking-cuff">
          <rect
            x="48"
            y="22"
            width="86"
            height="32"
            rx="15"
            fill={p.cuff}
            stroke={p.cuffShadow}
            strokeWidth="2.5"
          />
          <path
            d="M56 38 Q70 44 84 38 T112 38 T128 38"
            stroke={p.cuffShadow}
            strokeWidth="2.5"
            strokeLinecap="round"
            fill="none"
          />
          {/* Dois pompons pendurados */}
          <line x1="122" y1="52" x2="132" y2="66" stroke={p.loop} strokeWidth="2.2" />
          <line x1="116" y1="52" x2="120" y2="72" stroke={p.loop} strokeWidth="2.2" />
          <circle cx="132" cy="68" r="5.5" fill={p.cuff} stroke={p.cuffShadow} strokeWidth="1.5" />
          <circle cx="120" cy="74" r="5.5" fill={p.cuff} stroke={p.cuffShadow} strokeWidth="1.5" />
        </g>
      </svg>
    </div>
  );
}
