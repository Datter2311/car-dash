package vn.dat.cardash

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** Đổi dương lịch sang âm lịch Việt Nam (+7). Thuật toán Hồ Ngọc Đức. */
object AmLich {
    data class Ngay(val ngay: Int, val thang: Int, val nam: Int, val nhuan: Boolean)
    private val CAN = arrayOf("Giáp","Ất","Bính","Đinh","Mậu","Kỷ","Canh","Tân","Nhâm","Quý")
    private val CHI = arrayOf("Tý","Sửu","Dần","Mão","Thìn","Tỵ","Ngọ","Mùi","Thân","Dậu","Tuất","Hợi")
    private const val TZ = 7.0
    private fun i(d: Double) = floor(d).toInt()

    private fun jd(dd: Int, mm: Int, yy: Int): Int {
        val a = i((14 - mm) / 12.0); val y = yy + 4800 - a; val m = mm + 12 * a - 3
        var j = dd + i((153 * m + 2) / 5.0) + 365 * y + i(y / 4.0) - i(y / 100.0) + i(y / 400.0) - 32045
        if (j < 2299161) j = dd + i((153 * m + 2) / 5.0) + 365 * y + i(y / 4.0) - 32083
        return j
    }
    private fun newMoon(k: Int): Double {
        val t = k / 1236.85; val t2 = t*t; val t3 = t2*t; val dr = PI/180
        var jd1 = 2415020.75933 + 29.53058868*k + 0.0001178*t2 - 0.000000155*t3
        jd1 += 0.00033*sin((166.56+132.87*t-0.009173*t2)*dr)
        val m = 359.2242+29.10535608*k-0.0000333*t2-0.00000347*t3
        val mpr = 306.0253+385.81691806*k+0.0107306*t2+0.00001236*t3
        val f = 21.2964+390.67050646*k-0.0016528*t2-0.00000239*t3
        var c1 = (0.1734-0.000393*t)*sin(m*dr)+0.0021*sin(2*dr*m)
        c1 = c1-0.4068*sin(mpr*dr)+0.0161*sin(dr*2*mpr)
        c1 -= 0.0004*sin(dr*3*mpr)
        c1 = c1+0.0104*sin(dr*2*f)-0.0051*sin(dr*(m+mpr))
        c1 = c1-0.0074*sin(dr*(m-mpr))+0.0004*sin(dr*(2*f+m))
        c1 = c1-0.0004*sin(dr*(2*f-m))-0.0006*sin(dr*(2*f+mpr))
        c1 = c1+0.0010*sin(dr*(2*f-mpr))+0.0005*sin(dr*(2*mpr+m))
        val dt = if (t < -11) 0.001+0.000839*t+0.0002261*t2-0.00000845*t3-0.000000081*t*t3
        else -0.000278+0.000265*t+0.000262*t2
        return jd1 + c1 - dt
    }
    private fun nmd(k: Int) = i(newMoon(k) + 0.5 + TZ/24)
    private fun sunLong(jdn: Double): Double {
        val t = (jdn-2451545.0)/36525; val t2 = t*t; val dr = PI/180
        val m = 357.52910+35999.05030*t-0.0001559*t2-0.00000048*t*t2
        val l0 = 280.46645+36000.76983*t+0.0003032*t2
        var dl = (1.914600-0.004817*t-0.000014*t2)*sin(dr*m)
        dl += (0.019993-0.000101*t)*sin(dr*2*m)+0.000290*sin(dr*3*m)
        var l = (l0+dl)*dr; l -= PI*2*i(l/(PI*2)); return l
    }
    private fun sls(d: Int) = i(sunLong(d-0.5-TZ/24)/PI*6)
    private fun lm11(yy: Int): Int {
        val off = jd(31,12,yy)-2415021; val k = i(off/29.530588853); var nm = nmd(k)
        if (sls(nm) >= 9) nm = nmd(k-1); return nm
    }
    private fun leapOff(a11: Int): Int {
        val k = i((a11-2415021.076998695)/29.530588853+0.5); var x=1; var arc=sls(nmd(k+x)); var last: Int
        do { last=arc; x++; arc=sls(nmd(k+x)) } while (arc!=last && x<14); return x-1
    }
    fun tu(dd: Int, mm: Int, yy: Int): Ngay {
        val d = jd(dd,mm,yy); val k = i((d-2415021.076998695)/29.530588853)
        var ms = nmd(k+1); if (ms>d) ms = nmd(k)
        var a11 = lm11(yy); var b11 = a11; val ly0: Int
        if (a11>=ms) { ly0=yy; a11=lm11(yy-1) } else { ly0=yy+1; b11=lm11(yy+1) }
        var ly = ly0; val ld = d-ms+1; val diff = i((ms-a11)/29.0); var leap=false; var lm=diff+11
        if (b11-a11>365) { val lo=leapOff(a11); if (diff>=lo){ lm=diff+10; if(diff==lo) leap=true } }
        if (lm>12) lm-=12; if (lm>=11 && diff<4) ly-=1
        return Ngay(ld, lm, ly, leap)
    }
    fun tenNam(nam: Int) = CAN[(nam+6)%10] + " " + CHI[(nam+8)%12]
    fun homNay(): String {
        val c = java.util.Calendar.getInstance()
        val n = tu(c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.MONTH)+1, c.get(java.util.Calendar.YEAR))
        return "ÂL ${n.ngay}/${n.thang}${if (n.nhuan) " (nhuận)" else ""} · ${tenNam(n.nam)}"
    }
}
