package com.ServerShop.app.threads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.io.File;
import java.util.function.Consumer;

/**
 * Launches the report pipeline threads.
 * Thread 1 loads the source XML, thread 2 edits and writes the report XML,
 * threads 3 and 4 build HTML and PDF reports in parallel.
 * Stage ordering is enforced by PipelineMonitor (wait/notifyAll);
 * a coordinator thread waits for all workers with join().
 */
public final class ReportPipelineService {

    /**
     * Logger of pipeline lifecycle.
     * INFO - pipeline start and completion of all joins, WARN - coordinator interruption.
     */
    private static final Logger LOG = LogManager.getLogger(ReportPipelineService.class);

    private ReportPipelineService() { }

    /**
     * Starts all pipeline threads simultaneously.
     * Workers execute in order 1 → 2 → (3, 4) due to the monitor.
     *
     * @param sourceXml  source XML file with application data
     * @param editedXml  target file for the edited XML
     * @param htmlReport target file for the HTML report
     * @param pdfReport  target file for the PDF report
     * @param log        consumer for progress messages (thread-safe UI callback)
     * @param onFinished called after all worker threads complete
     */
    public static void start(File sourceXml, File editedXml, File htmlReport, File pdfReport,
                             Consumer<String> log, Runnable onFinished) {
        LOG.info("Запуск конвейера: потоки 1-4 + координатор");
        PipelineMonitor monitor = new PipelineMonitor();
        Thread loader = new Thread(new XmlLoadTask(sourceXml, monitor, log), "Поток-1 (загрузка XML)");
        Thread editor = new Thread(new XmlEditTask(monitor, editedXml, log), "Поток-2 (редактирование XML)");
        Thread reporterHtml = new Thread(new HtmlReportTask(monitor, editedXml, htmlReport, log), "Поток-3 (HTML-отчёт)");
        Thread reporterPdf = new Thread(new PdfReportTask(monitor, editedXml, pdfReport, log), "Поток-4 (PDF-отчёт)");

        loader.start();
        editor.start();
        reporterHtml.start();
        reporterPdf.start();

        Thread coordinator = new Thread(() -> {
            try {
                loader.join();
                editor.join();
                reporterHtml.join();
                reporterPdf.join();
                LOG.info("Координатор: все потоки завершены (join)");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOG.warn("Координатор прерван во время join");
            }
            onFinished.run();
        }, "Координатор");
        coordinator.setDaemon(true);
        coordinator.start();
    }
}