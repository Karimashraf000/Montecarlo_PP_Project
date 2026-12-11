#!/usr/bin/env python3
"""
Generate all benchmark plots (PNG) and copy-ready report tables (Markdown)
from CSV files produced by PiExperimentRunner.

Usage:
    python scripts/plot_results.py
    python scripts/plot_results.py --physical-cores 6
"""

import argparse
import csv
import math
import statistics
from collections import defaultdict
from pathlib import Path

import matplotlib
matplotlib.use("Agg")  # Non-interactive backend for automated run_all execution
import matplotlib.pyplot as plt


SIGMA_COEFF = 4.0 * math.sqrt((math.pi / 4.0) * (1.0 - math.pi / 4.0))  # ~1.6422


def to_float(value):
    if value is None or value.strip() == "":
        return None
    return float(value)


def read_csv(path: Path):
    if not path.exists():
        return []
    with path.open("r", encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def fmt_n(n: int) -> str:
    exp = round(math.log10(n))
    if 10 ** exp == n:
        return f"10^{exp}"
    return f"{n:,}"


def setup_style():
    plt.rcParams.update({
        "figure.dpi": 200,
        "savefig.dpi": 200,
        "font.size": 10.5,
        "axes.titlesize": 12.5,
        "axes.titleweight": "bold",
        "axes.labelsize": 11,
        "legend.fontsize": 9.5,
        "grid.alpha": 0.35,
        "axes.grid": True,
        "grid.linestyle": "--",
    })


def plot_convergence(conv_rows, out_path: Path):
    by_n = defaultdict(list)
    for r in conv_rows:
        by_n[int(r["N"])].append(float(r["piEstimate"]))

    ns = sorted(by_n.keys())
    all_x, all_y = [], []
    means = []
    for n in ns:
        vals = by_n[n]
        all_x.extend([n] * len(vals))
        all_y.extend(vals)
        means.append(statistics.mean(vals))

    # Smooth log-spaced x values for the theoretical +-1.64/sqrt(N) envelope
    log_min, log_max = math.log10(min(ns)), math.log10(max(ns))
    smooth_n = [10 ** (log_min + i * (log_max - log_min) / 250) for i in range(251)]
    upper = [math.pi + SIGMA_COEFF / math.sqrt(x) for x in smooth_n]
    lower = [math.pi - SIGMA_COEFF / math.sqrt(x) for x in smooth_n]

    fig, ax = plt.subplots(figsize=(8.0, 4.8))
    ax.fill_between(
        smooth_n, lower, upper,
        color="#4C72B0", alpha=0.18,
        label=r"Expected $\pm 1\sigma$ band ($\pi \pm 1.64/\sqrt{N}$)",
    )
    ax.plot(smooth_n, upper, color="#4C72B0", linestyle=":", linewidth=1.1, alpha=0.8)
    ax.plot(smooth_n, lower, color="#4C72B0", linestyle=":", linewidth=1.1, alpha=0.8)
    ax.axhline(math.pi, color="#C44E52", linestyle="--", linewidth=1.6, label=r"True $\pi \approx 3.14159$")

    ax.scatter(
        all_x, all_y,
        color="#1F77B4", alpha=0.55, s=34, zorder=3,
        label="Individual runs",
    )
    ax.plot(
        ns, means,
        color="#1B263B", marker="D", markersize=5.5, linewidth=1.5, zorder=4,
        label="Mean estimate per $N$",
    )

    ax.set_xscale("log")
    ax.set_xlabel("Number of random points $N$ (log scale)")
    ax.set_ylabel(r"Estimated $\hat{\pi}$")
    ax.set_title(r"Monte Carlo Convergence of $\hat{\pi}$ vs. Sample Size $N$")
    ax.legend(loc="upper right", frameon=True)
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def plot_error_vs_n(conv_rows, out_path: Path):
    by_n = defaultdict(list)
    for r in conv_rows:
        by_n[int(r["N"])].append(float(r["absError"]))

    ns = sorted(by_n.keys())
    mean_err = [statistics.mean(by_n[n]) for n in ns]
    theo_sigma = [SIGMA_COEFF / math.sqrt(n) for n in ns]
    theo_mae = [math.sqrt(2.0 / math.pi) * SIGMA_COEFF / math.sqrt(n) for n in ns]

    fig, ax = plt.subplots(figsize=(8.0, 4.8))
    # Faint individual points (skip exact 0 for log scale)
    indiv_x, indiv_y = [], []
    for n in ns:
        for e in by_n[n]:
            if e > 0:
                indiv_x.append(n)
                indiv_y.append(e)
    ax.scatter(indiv_x, indiv_y, color="#1F77B4", alpha=0.25, s=22, label="Individual run |error|")

    ax.plot(
        ns, mean_err,
        color="#1F77B4", marker="o", linewidth=2.0, markersize=6.5,
        label=r"Measured mean $|\hat{\pi} - \pi|$",
    )
    ax.plot(
        ns, theo_sigma,
        color="#C44E52", linestyle="--", linewidth=1.7,
        label=r"Reference $\sigma = 1.64 / \sqrt{N}$ (slope $-1/2$)",
    )
    ax.plot(
        ns, theo_mae,
        color="#55A868", linestyle=":", linewidth=1.6,
        label=r"Expected mean error $\approx 1.31 / \sqrt{N}$",
    )

    ax.set_xscale("log")
    ax.set_yscale("log")
    ax.set_xlabel("Number of random points $N$ (log scale)")
    ax.set_ylabel(r"Absolute error $|\hat{\pi} - \pi|$ (log scale)")
    ax.set_title(r"Monte Carlo Absolute Error vs. $N$ (Log-Log Scale)")
    ax.legend(loc="lower left", frameon=True)
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def plot_runtime_vs_threads(summary_rows, out_path: Path):
    seq_med = {}
    par_med = defaultdict(dict)
    thread_set = set()

    for r in summary_rows:
        n = int(r["N"])
        med = float(r["timeMedian"])
        if r["mode"] == "sequential":
            seq_med[n] = med
        else:
            t = int(r["numThreads"])
            par_med[n][t] = med
            thread_set.add(t)

    ns = sorted(par_med.keys())
    threads = sorted(thread_set)
    x_labels = ["Seq"] + [f"{t}T" for t in threads]
    x_pos = list(range(len(x_labels)))

    fig, ax = plt.subplots(figsize=(8.0, 4.8))
    markers = ["o", "s", "^", "D", "v"]
    for idx, n in enumerate(ns):
        y_vals = [seq_med.get(n)] + [par_med[n].get(t) for t in threads]
        ax.plot(
            x_pos, y_vals,
            marker=markers[idx % len(markers)], linewidth=2.0, markersize=6.5,
            label=f"$N = {fmt_n(n)}$",
        )

    ax.set_xticks(x_pos)
    ax.set_xticklabels(x_labels)
    ax.set_yscale("log")
    ax.set_xlabel("Execution mode / Thread pool size")
    ax.set_ylabel("Median runtime (ms, log scale)")
    ax.set_title("Runtime vs. Thread Pool Size Across Sample Sizes $N$")
    ax.legend(title="Sample size", loc="best", frameon=True)
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def plot_speedup_vs_threads(summary_rows, out_path: Path, physical_cores=None):
    par_sp = defaultdict(dict)
    thread_set = set()
    logical_cores = None

    for r in summary_rows:
        if r.get("cpuCores"):
            logical_cores = int(r["cpuCores"])
        if r["mode"] == "parallel":
            n = int(r["N"])
            t = int(r["numThreads"])
            sp = to_float(r["speedup"])
            if sp is not None:
                par_sp[n][t] = sp
                thread_set.add(t)

    ns = sorted(par_sp.keys())
    threads = sorted(thread_set)

    fig, ax = plt.subplots(figsize=(8.0, 4.8))
    ax.plot(
        threads, threads,
        color="#555555", linestyle="--", linewidth=1.4,
        label="Ideal linear speedup ($S = T$)",
    )
    ax.axhline(
        1.0, color="#C44E52", linestyle=":", linewidth=1.3,
        label="Sequential baseline ($S = 1.0$)",
    )

    markers = ["o", "s", "^", "D", "v"]
    for idx, n in enumerate(ns):
        ts = [t for t in threads if t in par_sp[n]]
        sps = [par_sp[n][t] for t in ts]
        ax.plot(
            ts, sps,
            marker=markers[idx % len(markers)], linewidth=2.0, markersize=6.5,
            label=f"$N = {fmt_n(n)}$",
        )

    if physical_cores is not None and min(threads) <= physical_cores <= max(threads):
        ax.axvline(
            physical_cores, color="#8172B3", linestyle="-.", linewidth=1.4,
            label=f"Physical cores ({physical_cores})",
        )

    info_lines = []
    if physical_cores is not None:
        info_lines.append(f"Physical cores: {physical_cores}")
    if logical_cores is not None:
        info_lines.append(f"Logical processors: {logical_cores}")
    if info_lines:
        ax.text(
            0.02, 0.96, "\n".join(info_lines),
            transform=ax.transAxes, va="top", ha="left", fontsize=9,
            bbox=dict(boxstyle="round,pad=0.35", facecolor="white", edgecolor="#CCCCCC", alpha=0.9),
        )

    ax.set_xticks(threads)
    ax.set_xlabel("Thread pool size $T$")
    ax.set_ylabel(r"Speedup $S = T_{\mathrm{seq}} / T_{\mathrm{par}}$")
    ax.set_title("Parallel Speedup vs. Thread Count")
    ax.set_ylim(bottom=0)
    ax.legend(loc="upper left", bbox_to_anchor=(0.0, 0.84) if info_lines else (0.0, 1.0), frameon=True)
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def plot_efficiency_vs_threads(summary_rows, out_path: Path):
    par_eff = defaultdict(dict)
    thread_set = set()

    for r in summary_rows:
        if r["mode"] == "parallel":
            n = int(r["N"])
            t = int(r["numThreads"])
            eff = to_float(r["efficiency"])
            if eff is not None:
                par_eff[n][t] = eff
                thread_set.add(t)

    ns = sorted(par_eff.keys())
    threads = sorted(thread_set)

    fig, ax = plt.subplots(figsize=(8.0, 4.8))
    ax.axhline(1.0, color="#555555", linestyle="--", linewidth=1.4, label="Ideal efficiency ($E = 1.0$)")

    markers = ["o", "s", "^", "D", "v"]
    for idx, n in enumerate(ns):
        ts = [t for t in threads if t in par_eff[n]]
        effs = [par_eff[n][t] for t in ts]
        ax.plot(
            ts, effs,
            marker=markers[idx % len(markers)], linewidth=2.0, markersize=6.5,
            label=f"$N = {fmt_n(n)}$",
        )

    ax.set_xticks(threads)
    ax.set_xlabel("Thread pool size $T$")
    ax.set_ylabel(r"Parallel efficiency $E = S / T$")
    ax.set_title("Parallel Efficiency vs. Thread Count")
    ax.set_ylim(0, 1.1)
    ax.legend(loc="best", frameon=True)
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def plot_numtasks_overhead(numtasks_rows, out_path: Path):
    seq_times = []
    par_times = defaultdict(list)
    n_val = None
    threads_val = None

    for r in numtasks_rows:
        n_val = int(r["N"])
        t_ms = float(r["timeMs"])
        if r["mode"] == "sequential":
            seq_times.append(t_ms)
        else:
            threads_val = int(r["numThreads"])
            par_times[int(r["numTasks"])].append(t_ms)

    if not seq_times or not par_times:
        return

    seq_med = statistics.median(seq_times)
    tasks_sorted = sorted(par_times.keys())
    par_meds = [statistics.median(par_times[m]) for m in tasks_sorted]
    speedups = [seq_med / m for m in par_meds]

    best_idx = min(range(len(par_meds)), key=lambda i: par_meds[i])

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(11.2, 4.4))

    ax1.plot(tasks_sorted, par_meds, marker="o", linewidth=2.0, color="#1F77B4", label="Parallel median runtime")
    ax1.axhline(seq_med, color="#C44E52", linestyle="--", linewidth=1.4, label=f"Sequential baseline ({seq_med:.1f} ms)")
    ax1.annotate(
        f"Best: {tasks_sorted[best_idx]} tasks\n({par_meds[best_idx]:.2f} ms)",
        xy=(tasks_sorted[best_idx], par_meds[best_idx]),
        xytext=(0, 18), textcoords="offset points", ha="center", fontsize=8.8,
        arrowprops=dict(arrowstyle="->", color="#333333"),
    )
    ax1.set_xscale("log")
    ax1.set_xlabel("Number of tasks $M$ (log scale)")
    ax1.set_ylabel("Median runtime (ms)")
    ax1.set_title("Runtime vs. Task Granularity")
    ax1.legend(loc="upper right", frameon=True)

    ax2.plot(tasks_sorted, speedups, marker="s", linewidth=2.0, color="#2CA02C", label="Speedup vs. sequential")
    ax2.axhline(1.0, color="#C44E52", linestyle=":", linewidth=1.3, label="Break-even ($S = 1.0$)")
    ax2.annotate(
        f"Peak: {speedups[best_idx]:.2f}x",
        xy=(tasks_sorted[best_idx], speedups[best_idx]),
        xytext=(0, -24), textcoords="offset points", ha="center", fontsize=8.8,
        arrowprops=dict(arrowstyle="->", color="#333333"),
    )
    ax2.set_xscale("log")
    ax2.set_xlabel("Number of tasks $M$ (log scale)")
    ax2.set_ylabel(r"Speedup $S = T_{\mathrm{seq}} / T_{\mathrm{par}}$")
    ax2.set_title("Speedup vs. Task Granularity")
    ax2.set_ylim(bottom=0)
    ax2.legend(loc="lower right", frameon=True)

    fig.suptitle(
        f"Effect of Task Count M (N = {fmt_n(n_val)}, Threads = {threads_val})",
        fontsize=13, fontweight="bold", y=1.02,
    )
    fig.tight_layout()
    fig.savefig(out_path, bbox_inches="tight")
    plt.close(fig)


def write_report_tables(runs_rows, summary_rows, conv_rows, out_path: Path):
    lines = ["# Report Tables (Auto-Generated from CSV)\n"]

    # --- Table 1: Accuracy by N (Sequential vs Parallel at highest thread count) ---
    if runs_rows:
        seq_pis = defaultdict(list)
        seq_errs = defaultdict(list)
        par_pis = defaultdict(lambda: defaultdict(list))
        par_errs = defaultdict(lambda: defaultdict(list))

        for r in runs_rows:
            n = int(r["N"])
            pi_val = float(r["piEstimate"])
            err_val = float(r["absError"])
            if r["mode"] == "sequential":
                seq_pis[n].append(pi_val)
                seq_errs[n].append(err_val)
            else:
                t = int(r["numThreads"])
                par_pis[n][t].append(pi_val)
                par_errs[n][t].append(err_val)

        ns = sorted(seq_pis.keys())
        max_t = max(max(par_pis[n].keys()) for n in ns if par_pis[n])

        lines.append(f"## Table 1: Accuracy by Sample Size N (Sequential vs. Parallel {max_t}T)\n")
        lines.append("| N | Seq Mean π | Par Mean π | Seq Mean |Err| | Par Mean |Err| | Par π Std | Expected σ (1.64/√N) |")
        lines.append("|---:|---:|---:|---:|---:|---:|---:|")
        for n in ns:
            s_pi = statistics.mean(seq_pis[n])
            p_pi = statistics.mean(par_pis[n][max_t])
            s_err = statistics.mean(seq_errs[n])
            p_err = statistics.mean(par_errs[n][max_t])
            p_std = statistics.stdev(par_pis[n][max_t]) if len(par_pis[n][max_t]) > 1 else 0.0
            sigma = SIGMA_COEFF / math.sqrt(n)
            lines.append(
                f"| {n:,} | {s_pi:.6f} | {p_pi:.6f} | {s_err:.6f} | {p_err:.6f} | {p_std:.6f} | {sigma:.6f} |"
            )
        lines.append("")

    # --- Table 2: Runtime, Speedup & Efficiency by N x Threads ---
    if summary_rows:
        lines.append("## Table 2: Runtime, Speedup, and Efficiency by N and Thread Count\n")
        lines.append("| Mode | N | Tasks | Threads | Median (ms) | Mean ± Std (ms) | Speedup | Efficiency |")
        lines.append("|:---|---:|---:|---:|---:|---:|---:|---:|")
        for r in summary_rows:
            sp = f"{float(r['speedup']):.2f}x" if r["speedup"] else "—"
            ef = f"{float(r['efficiency']) * 100:.1f}%" if r["efficiency"] else "—"
            lines.append(
                f"| {r['mode']} | {int(r['N']):,} | {r['numTasks']} | {r['numThreads']} | "
                f"{float(r['timeMedian']):.2f} | {float(r['timeMean']):.2f} ± {float(r['timeStd']):.2f} | "
                f"{sp} | {ef} |"
            )
        lines.append("")

    # --- Table 3: Repeatability across 10 runs (from convergence.csv at largest N) ---
    if conv_rows:
        max_n = max(int(r["N"]) for r in conv_rows)
        rep_rows = [r for r in conv_rows if int(r["N"]) == max_n]
        pis = [float(r["piEstimate"]) for r in rep_rows]
        errs = [float(r["absError"]) for r in rep_rows]
        times = [float(r["timeMs"]) for r in rep_rows]

        lines.append(f"## Table 3: Repeatability Across {len(rep_rows)} Runs (Sequential, N = {max_n:,})\n")
        lines.append("| Run | Estimated π | Absolute Error | Runtime (ms) |")
        lines.append("|---:|---:|---:|---:|")
        for r in rep_rows:
            lines.append(
                f"| {int(r['runIndex']) + 1} | {float(r['piEstimate']):.8f} | "
                f"{float(r['absError']):.8f} | {float(r['timeMs']):.2f} |"
            )
        lines.append(
            f"| **Mean** | **{statistics.mean(pis):.8f}** | **{statistics.mean(errs):.8f}** | **{statistics.mean(times):.2f}** |"
        )
        lines.append(
            f"| **Std Dev** | **{statistics.stdev(pis):.8f}** | **{statistics.stdev(errs):.8f}** | **{statistics.stdev(times):.2f}** |"
        )
        lines.append(
            f"| **Min / Max** | **{min(pis):.6f} / {max(pis):.6f}** | **{min(errs):.6f} / {max(errs):.6f}** | **{min(times):.2f} / {max(times):.2f}** |"
        )
        lines.append("")

    out_path.write_text("\n".join(lines), encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description="Generate Monte Carlo pi plots and report tables.")
    parser.add_argument("--results-dir", type=Path, default=None, help="Directory containing CSV files")
    parser.add_argument("--plots-dir", type=Path, default=None, help="Output directory for PNG plots")
    parser.add_argument("--physical-cores", type=int, default=None, help="Optional physical core count to annotate on speedup plot")
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    results_dir = args.results_dir or (repo_root / "results")
    plots_dir = args.plots_dir or (repo_root / "plots")
    plots_dir.mkdir(parents=True, exist_ok=True)

    setup_style()

    conv_rows = read_csv(results_dir / "convergence.csv")
    summary_rows = read_csv(results_dir / "results_summary.csv")
    runs_rows = read_csv(results_dir / "results_runs.csv")
    numtasks_rows = read_csv(results_dir / "numtasks.csv")

    generated = []

    if conv_rows:
        p1 = plots_dir / "convergence.png"
        plot_convergence(conv_rows, p1)
        generated.append(p1.name)

        p2 = plots_dir / "error_vs_n.png"
        plot_error_vs_n(conv_rows, p2)
        generated.append(p2.name)
    else:
        print("WARN: results/convergence.csv not found - skipping convergence & error plots.")

    if summary_rows:
        p3 = plots_dir / "runtime_vs_threads.png"
        plot_runtime_vs_threads(summary_rows, p3)
        generated.append(p3.name)

        p4 = plots_dir / "speedup_vs_threads.png"
        plot_speedup_vs_threads(summary_rows, p4, physical_cores=args.physical_cores)
        generated.append(p4.name)

        p5 = plots_dir / "efficiency_vs_threads.png"
        plot_efficiency_vs_threads(summary_rows, p5)
        generated.append(p5.name)
    else:
        print("WARN: results/results_summary.csv not found - skipping runtime/speedup/efficiency plots.")

    if numtasks_rows:
        p6 = plots_dir / "numtasks_overhead.png"
        plot_numtasks_overhead(numtasks_rows, p6)
        generated.append(p6.name)
    else:
        print("WARN: results/numtasks.csv not found - skipping numTasks plot.")

    tables_path = plots_dir / "report_tables.md"
    write_report_tables(runs_rows, summary_rows, conv_rows, tables_path)
    generated.append(tables_path.name)

    print(f"Plots & tables generated in {plots_dir}: {', '.join(generated)}")


if __name__ == "__main__":
    main()