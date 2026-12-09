# Living World

A Minecraft Fabric mod for Minecraft Java 1.21.4. Built with Java 21.

## Downloads

For public downloads, use the **Assets** section of a versioned GitHub Release:
https://github.com/yuseef824/LivingWorld/releases

Download the `.jar` file directly. Do not download the source archive or a GitHub Actions artifact ZIP as the mod itself.

## Verify a download

Each release includes `SHA256SUMS.txt`. Compare the SHA-256 checksum of the downloaded JAR with the value in that file before installing it.

On Windows PowerShell:
```powershell
Get-FileHash .\livingworld-0.1.0.jar -Algorithm SHA256
```

A successful automated build only confirms that the project compiled; it is not a malware certification. The source code is available in this repository so users can inspect it. If Chrome warns about a download, do not bypass the warning unless the file has been independently checked and its origin verified.

## Requirements

- Minecraft Java 1.21.4
- Fabric Loader
- Fabric API
- Java 21
