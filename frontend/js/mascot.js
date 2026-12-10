/**
 * PSYRA Robot Mascot SVG generator.
 * Renders a warm, friendly animated robot companion without external image dependencies.
 */
(function () {
  function createMascotSvg(options = {}) {
    const size = options.size || 180;
    const mood = options.mood || 'calm';
    const mouthPath =
      mood === 'happy'
        ? 'M82 96 Q100 112 118 96'
        : mood === 'comforting'
        ? 'M86 98 Q100 105 114 98'
        : 'M84 96 Q100 108 116 96';

    return `
      <svg class="mascot-svg" width="${size}" height="${size}" viewBox="0 0 200 200" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="PSYRA friendly robot mascot">
        <!-- Soft drop shadow -->
        <ellipse cx="100" cy="184" rx="46" ry="8" fill="rgba(125,90,68,0.14)"/>

        <!-- Antenna -->
        <line x1="100" y1="36" x2="100" y2="20" stroke="#8B6B55" stroke-width="5" stroke-linecap="round"/>
        <circle class="mascot-antenna-glow" cx="100" cy="16" r="8" fill="#F6D1CB" stroke="#8B6B55" stroke-width="3"/>

        <!-- Ears / Headphones -->
        <rect x="34" y="68" width="16" height="36" rx="8" fill="#E2DAF5" stroke="#8B6B55" stroke-width="3"/>
        <rect x="150" y="68" width="16" height="36" rx="8" fill="#E2DAF5" stroke="#8B6B55" stroke-width="3"/>

        <!-- Head -->
        <rect x="48" y="38" width="104" height="82" rx="30" fill="#FFF9F2" stroke="#8B6B55" stroke-width="4"/>

        <!-- Face visor -->
        <rect x="62" y="54" width="76" height="52" rx="20" fill="#3B2D23"/>

        <!-- Friendly eyes -->
        <ellipse class="mascot-eye" cx="84" cy="76" rx="6" ry="7.5" fill="#FBE0CA"/>
        <ellipse class="mascot-eye" cx="116" cy="76" rx="6" ry="7.5" fill="#FBE0CA"/>
        <circle cx="86" cy="73.5" r="2" fill="#FFFFFF"/>
        <circle cx="118" cy="73.5" r="2" fill="#FFFFFF"/>

        <!-- Rosy cheeks -->
        <circle cx="72" cy="90" r="5" fill="#F5CAC3" opacity="0.85"/>
        <circle cx="128" cy="90" r="5" fill="#F5CAC3" opacity="0.85"/>

        <!-- Smile -->
        <path d="${mouthPath}" stroke="#FBE0CA" stroke-width="4" stroke-linecap="round" fill="none"/>

        <!-- Body -->
        <rect x="64" y="122" width="72" height="50" rx="22" fill="#FBE0CA" stroke="#8B6B55" stroke-width="4"/>

        <!-- Heart emblem -->
        <path d="M100 156 C92 149 85 144 85 138 C85 133.5 88.5 130 93 130 C96 130 98.5 131.5 100 134 C101.5 131.5 104 130 107 130 C111.5 130 115 133.5 115 138 C115 144 108 149 100 156 Z" fill="#F5CAC3" stroke="#8B6B55" stroke-width="2.5"/>

        <!-- Gentle waving arms -->
        <path d="M62 135 Q42 130 38 114" stroke="#8B6B55" stroke-width="6" stroke-linecap="round" fill="none"/>
        <circle cx="38" cy="112" r="6" fill="#D5E8D4" stroke="#8B6B55" stroke-width="3"/>
        <path d="M138 135 Q158 144 160 158" stroke="#8B6B55" stroke-width="6" stroke-linecap="round" fill="none"/>
        <circle cx="160" cy="160" r="6" fill="#D5E8D4" stroke="#8B6B55" stroke-width="3"/>
      </svg>
    `;
  }

  window.PsyraMascot = {
    render(containerId, options) {
      const el = typeof containerId === 'string' ? document.getElementById(containerId) : containerId;
      if (el) {
        el.innerHTML = createMascotSvg(options);
      }
    },
    svg(options) {
      return createMascotSvg(options);
    }
  };
})();
