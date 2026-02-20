(() => {
    // --- helpers ---
    function safeParseAttr(raw) {
        if (!raw) return [];
        try { return JSON.parse(raw); }
        catch(e) {
            try { return JSON.parse(raw.replace(/'/g,'"')); }
            catch(e2) { try { return eval(raw); } catch(e3) { return []; } }
        }
    }

    function ensureLength(arr, len, pad) {
        const out = Array.isArray(arr) ? arr.slice(0) : [];
        while(out.length < len) out.unshift(pad);
        return out.slice(-len);
    }

    // plugin para texto centrado en donuts
    const centerTextPlugin = {
        id: 'centerTextPlugin',
        afterDraw(chart) {
            const opts = chart.config.options?.plugins?.centerText;
            if(!opts) return;

            const ctx = chart.ctx;
            const width = chart.width;
            const height = chart.height;

            ctx.save();
            const fontSize = opts.fontSize || Math.round(Math.min(width, height) / 8);
            ctx.font = `${opts.fontWeight || '600'} ${fontSize}px ${opts.fontFamily || 'Arial'}`;
            ctx.textBaseline = 'middle';
            ctx.fillStyle = opts.color || '#000';

            const text = opts.text || '';
            const textX = Math.round((width - ctx.measureText(text).width) / 2);
            const textY = Math.round(height / 2);

            ctx.fillText(text, textX, textY);
            ctx.restore();
        }
    };

    // Donut chart initialization helper
    function initDonut(id, dataAttrs, labels, colors, centerFormatter) {
        const canvas = document.getElementById(id);
        if(!canvas || typeof Chart === 'undefined') return;

        // Destroy existing instance
        if(canvas._chartInstance) {
            try { canvas._chartInstance.destroy(); } catch(e) {}
        }

        const dataset = dataAttrs.map(k => Number(canvas.dataset[k] || 0));
        const total = dataset.reduce((s, v) => s + v, 0);
        const centerText = centerFormatter ? centerFormatter(dataset, total) : (total > 0 ? `${Math.round((dataset[0] / total) * 100)}%` : 'N/A');

        const chart = new Chart(canvas.getContext('2d'), {
            type: 'doughnut',
            data: {
                labels: labels,
                datasets: [{
                    data: dataset,
                    backgroundColor: colors,
                    borderWidth: 1,
                    borderColor: 'white'
                }]
            },
            options: {
                cutout: '70%',
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: {
                            boxWidth: 12,
                            padding: 15
                        }
                    },
                    tooltip: {
                        callbacks: {
                            label: ctx => `${ctx.label}: ${ctx.raw}`
                        }
                    },
                    centerText: {
                        text: centerText,
                        fontSize: 18,
                        fontWeight: '700',
                        color: '#212529'
                    }
                }
            },
            plugins: [centerTextPlugin]
        });

        canvas._chartInstance = chart;
    }

    document.addEventListener('DOMContentLoaded', function() {
        // Check if Chart.js is loaded
        if(typeof Chart === 'undefined') {
            console.warn('Chart.js no está cargado. Añade el CDN o paquete.');
            return;
        }

        // ---------- Toggle QR Code ----------
        document.getElementById('toggleQrBtn')?.addEventListener('click', function() {
            const qrContainer = document.getElementById('qrContainer');
            qrContainer.classList.toggle('d-none');
            this.innerHTML = qrContainer.classList.contains('d-none')
                ? '<i class="bi bi-qr-code me-2"></i>Mostrar QR'
                : '<i class="bi bi-x-circle me-2"></i>Ocultar QR';
        });

        // ---------- DONUT: Resultados Globales ----------
        initDonut(
            'donutResultados',
            ['ganados', 'empatados', 'perdidos'],
            ['Ganados', 'Empatados', 'Perdidos'],
            ['#0d6efd', '#ffc107', '#dc3545'],
            (d, t) => t > 0 ? `${Math.round((d[0] / t) * 100)}%` : 'N/A'
        );

        // ---------- DONUT: Participaciones vs Cancelaciones ----------
        initDonut(
            'donutParticipaciones',
            ['participaciones', 'cancelaciones'],
            ['Jugadas', 'Canceladas'],
            ['#198754', '#adb5bd'],
            (d, t) => t > 0 ? `${Math.round((d[0] / t) * 100)}%` : 'N/A'
        );

        // ---------- LAST5 Chart (barras + línea) ----------
        (function initLast5() {
            const bridge = document.getElementById('playerStatsData');
            if(!bridge) return;

            const rawLabels = bridge.getAttribute('data-labels');
            const rawGoles = bridge.getAttribute('data-goles');
            const rawAsis = bridge.getAttribute('data-asistencias');

            const labels = ensureLength(safeParseAttr(rawLabels).map(String), 5, '-');
            const goles = ensureLength(safeParseAttr(rawGoles).map(n => Number(n || 0)), 5, 0);
            const asis = ensureLength(safeParseAttr(rawAsis).map(n => Number(n || 0)), 5, 0);

            const ctx = document.getElementById('last5Chart');
            if(!ctx) return;

            // Destroy previous instance
            if(ctx._chartInstance) {
                try { ctx._chartInstance.destroy(); } catch(e) {}
            }

            const chart = new Chart(ctx.getContext('2d'), {
                type: 'bar',
                data: {
                    labels: labels,
                    datasets: [
                        {
                            label: 'Goles',
                            data: goles,
                            type: 'bar',
                            yAxisID: 'y',
                            backgroundColor: 'rgba(13, 110, 253, 0.7)',
                            borderColor: 'rgba(13, 110, 253, 1)',
                            borderWidth: 1,
                            borderRadius: 6,
                            maxBarThickness: 28
                        },
                        {
                            label: 'Asistencias',
                            data: asis,
                            type: 'line',
                            yAxisID: 'y',
                            tension: 0.3,
                            borderColor: '#ffc107',
                            backgroundColor: 'rgba(255, 193, 7, 0.15)',
                            pointBackgroundColor: '#ffc107',
                            pointBorderColor: '#fff',
                            pointBorderWidth: 2,
                            pointRadius: 4,
                            pointHoverRadius: 6,
                            fill: true
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    interaction: { mode: 'index', intersect: false },
                    plugins: {
                        legend: {
                            position: 'top',
                            labels: {
                                usePointStyle: true,
                                padding: 15
                            }
                        },
                        tooltip: {
                            mode: 'index',
                            intersect: false,
                            backgroundColor: 'rgba(0, 0, 0, 0.7)',
                            padding: 10,
                            cornerRadius: 6
                        }
                    },
                    scales: {
                        y: {
                            beginAtZero: true,
                            ticks: {
                                precision: 0,
                                font: {
                                    size: 11
                                }
                            },
                            grid: {
                                color: 'rgba(0, 0, 0, 0.05)'
                            }
                        },
                        x: {
                            grid: {
                                display: false
                            },
                            ticks: {
                                font: {
                                    size: 11
                                }
                            }
                        }
                    }
                }
            });

            ctx._chartInstance = chart;
        })();
    });
})();

// Toggle para mostrar/ocultar QR en estadísticas
document.addEventListener('DOMContentLoaded', function() {
    const toggleBtn = document.getElementById('toggleQrBtn');
    const qrContainer = document.getElementById('qrContainer');
    if (toggleBtn && qrContainer) {
        toggleBtn.addEventListener('click', function() {
            qrContainer.classList.toggle('d-none');
            toggleBtn.textContent = qrContainer.classList.contains('d-none') ? 'Mostrar QR' : 'Ocultar QR';
        });
    }
});