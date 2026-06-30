type LogoProps = {
  size?: number;
  dark?: boolean;
};

export function Logo({ size = 44, dark = false }: LogoProps) {
  const bg = dark ? "rgba(24, 170, 167, .12)" : "rgba(255,255,255,.18)";
  const drop = dark ? "#18aaa7" : "#ffffff";
  const inner = dark ? "#ffffff" : "#18aaa7";

  return (
    <div className="logo-mark" style={{ width: size, height: size, borderRadius: size * 0.28, background: bg }}>
      <span
        className="logo-drop"
        style={{
          width: size * 0.38,
          height: size * 0.52,
          borderRadius: size,
          background: drop
        }}
      />
      <span
        className="logo-inner"
        style={{
          width: size * 0.22,
          height: size * 0.22,
          transform: `translateY(${size * 0.12}px)`,
          background: inner
        }}
      />
    </div>
  );
}
