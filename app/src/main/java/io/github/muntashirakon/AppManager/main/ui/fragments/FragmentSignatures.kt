package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.pm.Signature
import androidx.lifecycle.lifecycleScope
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.formatTime
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.Locale

class FragmentSignatures : BaseFragmentBinding<FragmentInfoBinding>() {

    companion object {
        fun newInstance(packageName: String): FragmentSignatures {
            return FragmentSignatures().newInstance(FragmentSignatures(), packageName)
        }
    }

    override fun loadData() {
        // 整个流程全在 IO 线程，彻底不卡 UI
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val infoList = mutableListOf<CommonAdapter.InfoItem>()
                val certs = mutableListOf<Signature>()

                packageInfo.signingInfo?.apkContentsSigners?.forEach {
                    certs.add(it)
                }

                if (certs.isEmpty()) {
                    infoList.add(CommonAdapter.InfoItem("提示", "未获取到签名信息"))
                } else {
                    certs.forEachIndexed { index, signature ->
                        val cert = signatureToCert(signature.toByteArray())
                        addCertInfo(infoList, cert) // 全部耗时计算都在 IO 线程
                    }
                }

                // 只有最后提交列表切主线程
                withContext(Dispatchers.Main) {
                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemLongClickListener { item ->
                        val fullPath = "${item.title}/${item.desc}"
                        ClipboardUtils.copyToClipboard(
                            requireContext(),
                            "签名",
                            fullPath
                        )
                        true
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    handleException(getString(R.string.msg_failed_get_info), e)
                }
            }
        }
    }

    private fun addCertInfo(infoList: MutableList<CommonAdapter.InfoItem>, cert: X509Certificate) {
        infoList.add(CommonAdapter.InfoItem("证书所有者", cert.subjectDN.toString()))
        infoList.add(CommonAdapter.InfoItem("证书发行者", cert.issuerDN.toString()))
        infoList.add(CommonAdapter.InfoItem("发布日期", formatTime(cert.notBefore.time)))
        infoList.add(CommonAdapter.InfoItem("到期日期", formatTime(cert.notAfter.time)))

        infoList.add(CommonAdapter.InfoItem("MD5", getFingerprint(cert.encoded, "MD5")))
        infoList.add(CommonAdapter.InfoItem("SHA-1", getFingerprint(cert.encoded, "SHA-1")))
        infoList.add(CommonAdapter.InfoItem("SHA-256", getFingerprint(cert.encoded, "SHA-256")))
        infoList.add(CommonAdapter.InfoItem("SHA-384", getFingerprint(cert.encoded, "SHA-384")))
        infoList.add(CommonAdapter.InfoItem("SHA-512", getFingerprint(cert.encoded, "SHA-512")))

        infoList.add(CommonAdapter.InfoItem("签名算法", cert.sigAlgName))
        infoList.add(CommonAdapter.InfoItem("签名算法OID", cert.sigAlgOID))
        infoList.add(CommonAdapter.InfoItem("证书序列号", cert.serialNumber.toString()))

        infoList.add(CommonAdapter.InfoItem("CharString", hexEncode(cert.encoded)))
        infoList.add(CommonAdapter.InfoItem("签名", hexEncode(cert.signature)))

        val publicKey = cert.publicKey
        infoList.add(CommonAdapter.InfoItem("公钥格式", publicKey.format ?: "无"))
        infoList.add(CommonAdapter.InfoItem("公钥算法", publicKey.algorithm))

        if (publicKey is RSAPublicKey) {
            infoList.add(CommonAdapter.InfoItem("公钥指数", publicKey.publicExponent.toString()))
            infoList.add(CommonAdapter.InfoItem("模数大小", "${publicKey.modulus.bitLength()} bit"))

            val modulusString = publicKey.modulus.toString(16).lowercase(Locale.ROOT)
                .padStart(64, '0').chunked(2).joinToString(":")
            infoList.add(CommonAdapter.InfoItem("模数", "00:$modulusString"))
        } else {
            infoList.add(CommonAdapter.InfoItem("公钥信息", "非RSA密钥"))
        }
    }

    private fun signatureToCert(sig: ByteArray): X509Certificate {
        val factory = java.security.cert.CertificateFactory.getInstance("X.509")
        return factory.generateCertificate(sig.inputStream()) as X509Certificate
    }

    private fun getFingerprint(bytes: ByteArray, algorithm: String): String {
        return try {
            val md = MessageDigest.getInstance(algorithm)
            val hash = md.digest(bytes)
            hash.joinToString(":") { "%02x".format(it) }.uppercase()
        } catch (e: Exception) {
            "计算失败"
        }
    }

    private fun hexEncode(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (b in bytes) sb.append(String.format("%02X", b))
        return sb.toString()
    }

}