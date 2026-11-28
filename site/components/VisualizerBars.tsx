type VisualizerBarsProps = {
  bars?: number;
  height?: number;
  className?: string;
};

const steps = [8, 16, 24, 8, 16, 24, 12, 20];

export default function VisualizerBars({
  bars = 14,
  height = 24,
  className = "",
}: VisualizerBarsProps) {
  return (
    <div
      aria-hidden="true"
      className={`flex items-end gap-2 ${className}`}
      style={{ height }}
    >
      {Array.from({ length: bars }).map((_, index) => (
        <span
          key={index}
          className="cava-bar"
          style={{ height: `${steps[index % steps.length]}px` }}
        />
      ))}
    </div>
  );
}
