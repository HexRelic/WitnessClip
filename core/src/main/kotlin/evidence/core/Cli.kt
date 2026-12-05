// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 HexRelic

package evidence.core

import java.io.BufferedInputStream
import java.io.File
import kotlin.system.exitProcess

/**
 * Stand-alone verifier: `verify [--revocation-list <status.json>] <recording.flac>`. Exit code 0 = no failed check.
 * The option replaces the bundled copy of Google's attestation revocation list with one the user downloaded.
 */
fun main(args: Array<String>) {
    var revocations = Attestation.bundledRevocations
    val files = ArrayList<String>()
    var i = 0
    while (i < args.size) {
        if (args[i] == "--revocation-list" && i + 1 < args.size) {
            val f = File(args[++i])
            revocations = try { RevocationList.parse(f.readText(), "the revocation list in ${f.name}") } catch (e: Exception) {
                System.err.println("cannot read revocation list $f: ${e.message}"); exitProcess(2)
            }
        } else files.add(args[i])
        i++
    }
    if (files.size != 1 || files[0].startsWith("--")) { System.err.println("usage: verify [--revocation-list <status.json>] <recording.flac>"); exitProcess(2) }
    val report = BufferedInputStream(File(files[0]).inputStream(), 1 shl 16).use { Verifier.verify(it, revocations) }
    report.manifest?.let {
        println("Device ID  ${shortDeviceId(it.keys.deviceId)}  (${it.keys.deviceId})")
        println("Recording  ${it.sessionId}  %.1f s  ${it.audio.sampleRate} Hz ${it.audio.bits}-bit ${it.audio.channels} ch".format(report.audioSeconds))
    }
    for (c in report.checks) println("%-5s %-12s %s".format(c.status, c.id, c.detail))
    println(if (report.failed) "RESULT: NOT VALID" else "RESULT: no failed checks")
    exitProcess(if (report.failed) 1 else 0)
}
